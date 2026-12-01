package cc.fascinated.monitor.alert.engine;

import cc.fascinated.monitor.alert.destination.AlertDeliveryOutcome;
import cc.fascinated.monitor.alert.destination.AlertDestinationRepository;
import cc.fascinated.monitor.alert.destination.AlertDestinationRow;
import cc.fascinated.monitor.alert.destination.AlertNotification;
import cc.fascinated.monitor.alert.destination.delivery.AlertDeliveryException;
import cc.fascinated.monitor.alert.destination.delivery.AlertDestinationTarget;
import cc.fascinated.monitor.alert.destination.delivery.AlertDestinationTargets;
import cc.fascinated.monitor.alert.event.AlertEventRow;
import cc.fascinated.monitor.alert.event.AlertEventService;
import cc.fascinated.monitor.alert.model.AlertTransition;
import cc.fascinated.monitor.alert.model.MonitorAlertProperties;
import cc.fascinated.monitor.metrics.platform.collector.PlatformMetricsRecorder;
import cc.fascinated.monitor.alert.model.AlertSignal;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.TimeUnit;

/**
 * Turns evaluator signals into persisted events and webhook deliveries on a single virtual-thread worker.
 * Signals arriving within the coalesce window go out together, one message per destination. Failed deliveries that
 * are worth retrying are re-attempted from a scheduler, so a slow destination never blocks the worker.
 */
@Slf4j
@Component
public class AlertDispatcher {
    private static final int LATEST_SEQUENCE_CAPACITY = 10_000;

    private final MonitorAlertProperties properties;
    private final AlertEventService eventService;
    private final AlertDestinationRepository destinationRepository;
    private final AlertDestinationTargets targets;
    private final PlatformMetricsRecorder recorder;
    /** Bounded by admission control in {@link #submit}, not by the queue itself, so resolves can always get in. */
    private final BlockingQueue<AlertSignal> queue = new LinkedBlockingQueue<>();
    private final ScheduledThreadPoolExecutor retryScheduler =
            new ScheduledThreadPoolExecutor(1, Thread.ofVirtual().name("alert-retry-", 0).factory());
    private final AtomicLong sequence = new AtomicLong();
    /**
     * Newest delivery sequence number per event, so a retry can tell it was overtaken (e.g. a FIRING retry after
     * the RESOLVED already went out). Size-capped; an evicted event is simply never considered overtaken.
     */
    private final Map<Long, Long> latestSequenceByEvent = Collections.synchronizedMap(
            new LinkedHashMap<>(16, 0.75f, false) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<Long, Long> eldest) {
                    return size() > LATEST_SEQUENCE_CAPACITY;
                }
            });
    private volatile boolean running;
    private Thread worker;

    /** Delivery unit: the notification and the event it belongs to. */
    private record Pending(AlertNotification notification, long eventId, long sequence) {}

    /** Outcome of one delivery attempt; {@code retryDelay} is set when a retry is still worthwhile. */
    private record Attempt(boolean delivered, String error, @Nullable Duration retryDelay) {}

    public AlertDispatcher(MonitorAlertProperties properties, AlertEventService eventService,
                           AlertDestinationRepository destinationRepository, AlertDestinationTargets targets,
                           PlatformMetricsRecorder recorder) {
        this.properties = properties;
        this.eventService = eventService;
        this.destinationRepository = destinationRepository;
        this.targets = targets;
        this.recorder = recorder;
    }

    @PostConstruct
    void start() {
        this.running = true;
        this.worker = Thread.ofVirtual().name("alert-dispatcher").start(this::run);
    }

    @PreDestroy
    void stop() {
        this.running = false;
        this.retryScheduler.shutdownNow();
        if (this.worker != null) {
            this.worker.interrupt();
        }
    }

    /**
     * Never blocks. When the queue is at capacity new firing/repeat/escalation signals are dropped and counted, but
     * a resolve is always accepted: losing one would leave the event open forever and the alert never clearing.
     */
    public void submit(AlertSignal signal) {
        if (signal.transition() != AlertTransition.RESOLVED && this.queue.size() >= this.properties.getQueueCapacity()) {
            this.recorder.recordAlertDropped();
            log.warn("Alert queue full, dropping {} for rule {}", signal.transition(), signal.ruleId());
            return;
        }
        this.queue.add(signal);
    }

    private void run() {
        while (this.running) {
            try {
                AlertSignal first = this.queue.poll(1, TimeUnit.SECONDS);
                if (first == null) {
                    continue;
                }
                List<AlertSignal> batch = new ArrayList<>();
                batch.add(first);
                collect(batch);
                process(batch);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                return;
            } catch (RuntimeException ex) {
                log.error("Alert dispatcher failed to process a batch", ex);
            }
        }
    }

    private void collect(List<AlertSignal> batch) throws InterruptedException {
        long deadline = System.nanoTime() + this.properties.getCoalesceWindow().toNanos();
        while (batch.size() < this.properties.getMaxBatchSize()) {
            long remaining = deadline - System.nanoTime();
            if (remaining <= 0) {
                return;
            }
            AlertSignal next = this.queue.poll(remaining, TimeUnit.NANOSECONDS);
            if (next == null) {
                return;
            }
            batch.add(next);
        }
    }

    private void process(List<AlertSignal> batch) {
        Map<Long, List<Pending>> byDestination = new HashMap<>();
        for (AlertSignal signal : batch) {
            Optional<AlertEventRow> event = this.eventService.apply(signal);
            if (event.isEmpty() || signal.notification() == null) {
                continue;
            }
            long eventId = event.get().getId();
            long signalSequence = this.sequence.incrementAndGet();
            this.latestSequenceByEvent.put(eventId, signalSequence);
            for (Long destinationId : signal.destinationIds()) {
                byDestination.computeIfAbsent(destinationId, ignored -> new ArrayList<>())
                        .add(new Pending(signal.notification(), eventId, signalSequence));
            }
        }
        deliverAll(byDestination, 1);
    }

    /**
     * Makes one delivery attempt per destination and persists the final results together. A retryable failure is
     * scheduled instead and reports its own final result later, so each destination counts once in the metrics.
     */
    private void deliverAll(Map<Long, List<Pending>> byDestination, int attempt) {
        Set<Long> sent = new HashSet<>();
        Map<Long, String> failed = new HashMap<>();
        byDestination.forEach((destinationId, pending) -> {
            List<Long> eventIds = pending.stream().map(Pending::eventId).distinct().toList();
            Attempt result = attempt(destinationId, pending, attempt);
            if (result.delivered()) {
                this.recorder.recordAlertNotification(AlertDeliveryOutcome.SENT.label());
                sent.addAll(eventIds);
            } else if (result.retryDelay() != null && attempt < Math.max(1, this.properties.getMaxDeliveryAttempts())) {
                scheduleRetry(destinationId, pending, attempt + 1, result.retryDelay());
            } else {
                this.recorder.recordAlertNotification(AlertDeliveryOutcome.FAILED.label());
                eventIds.forEach(id -> failed.put(id, result.error()));
            }
        });
        if (!sent.isEmpty()) {
            this.eventService.markNotified(sent, Instant.now());
        }
        // after the successes, so an event that reached one destination but not another still shows the error
        Map<String, List<Long>> byError = new HashMap<>();
        failed.forEach((eventId, error) -> byError.computeIfAbsent(error, ignored -> new ArrayList<>()).add(eventId));
        byError.forEach((error, eventIds) -> this.eventService.markFailed(eventIds, error));
    }

    /**
     * Drops pending notifications that a newer signal for the same event has overtaken since they were scheduled.
     * Retries run off the worker thread, so without this a retried FIRING could land after the RESOLVED.
     */
    private List<Pending> dropOvertaken(List<Pending> pending) {
        return pending.stream()
                .filter(item -> this.latestSequenceByEvent.getOrDefault(item.eventId(), item.sequence())
                        <= item.sequence())
                .toList();
    }

    /** Discards queued signals and scheduled retries; used by tests to isolate state between runs. */
    public void reset() {
        this.queue.clear();
        this.retryScheduler.getQueue().clear();
        this.latestSequenceByEvent.clear();
    }

    private void scheduleRetry(long destinationId, List<Pending> pending, int attempt, Duration delay) {
        try {
            this.retryScheduler.schedule(() -> {
                try {
                    List<Pending> current = dropOvertaken(pending);
                    if (!current.isEmpty()) {
                        deliverAll(Map.of(destinationId, current), attempt);
                    }
                } catch (RuntimeException ex) {
                    log.error("Alert delivery retry to destination {} failed", destinationId, ex);
                }
            }, delay.toNanos(), TimeUnit.NANOSECONDS);
        } catch (RejectedExecutionException ex) {
            log.warn("Alert delivery to destination {} abandoned, shutting down", destinationId);
        }
    }

    private Attempt attempt(long destinationId, List<Pending> pending, int attempt) {
        Optional<AlertDestinationRow> destination = this.destinationRepository.findById(destinationId);
        if (destination.isEmpty()) {
            return new Attempt(false, "Destination no longer exists", null);
        }
        List<AlertNotification> notifications = pending.stream().map(Pending::notification).toList();
        try {
            AlertDestinationTarget target = this.targets.forDestination(destination.get());
            destination.get().getType().send(notifications, target);
            return new Attempt(true, "", null);
        } catch (AlertDeliveryException ex) {
            log.warn("Alert delivery to destination {} failed: {}", destinationId, ex.getMessage());
            return new Attempt(false, ex.getMessage(), ex.isRetryable() ? retryDelay(ex, attempt) : null);
        } catch (RuntimeException ex) {
            log.error("Alert delivery to destination {} failed unexpectedly", destinationId, ex);
            return new Attempt(false, "Unexpected error: " + ex.getMessage(), null);
        }
    }

    private Duration retryDelay(AlertDeliveryException ex, int attempt) {
        Duration delay = ex.getRetryAfter() != null
                ? ex.getRetryAfter()
                : this.properties.getBaseBackoff().multipliedBy(1L << (attempt - 1));
        return delay.compareTo(this.properties.getMaxRetryDelay()) > 0 ? this.properties.getMaxRetryDelay() : delay;
    }
}
