package cc.fascinated.monitor.alert.event;

import cc.fascinated.monitor.alert.model.AlertResolveReason;
import cc.fascinated.monitor.alert.model.AlertSignal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Persistence of alert events, called from the dispatcher worker (never from the ingest thread). */
@Service
public class AlertEventService {
    private static final int MAX_ERROR_LENGTH = 500;

    private final AlertEventRepository eventRepository;

    public AlertEventService(AlertEventRepository eventRepository) {
        this.eventRepository = eventRepository;
    }

    /**
     * Applies a signal to the event log. Returns the event the notification belongs to, or empty when
     * nothing should be sent (a duplicate firing, or a resolve for an event we never recorded).
     */
    @Transactional
    public Optional<AlertEventRow> apply(AlertSignal signal) {
        Optional<AlertEventRow> open = this.eventRepository
                .findFirstByRuleIdAndServerIdAndSeriesKeyAndResolvedAtIsNull(
                        signal.ruleId(), signal.serverId(), signal.seriesKey());
        return switch (signal.transition()) {
            case FIRING -> open.isPresent() ? Optional.empty() : Optional.of(this.eventRepository.save(new AlertEventRow(
                    signal.ruleId(), signal.serverId(), signal.seriesKey(), signal.at(), signal.peakValue())));
            case REPEAT -> {
                open.ifPresent(event -> event.setPeakValue(Math.max(event.getPeakValue(), signal.peakValue())));
                yield open;
            }
            case ESCALATED -> {
                open.ifPresent(event -> {
                    event.setPeakValue(Math.max(event.getPeakValue(), signal.peakValue()));
                    event.setSilencedAt(null);
                    event.setSilencedValue(null);
                });
                yield open;
            }
            case RESOLVED -> {
                open.ifPresent(event -> {
                    event.setResolvedAt(signal.at());
                    event.setResolveReason(signal.resolveReason());
                    event.setPeakValue(signal.peakValue());
                });
                yield signal.notification() == null ? Optional.empty() : open;
            }
        };
    }

    /** Records that the events were delivered and clears their previous error. */
    @Transactional
    public void markNotified(Collection<Long> eventIds, Instant at) {
        for (AlertEventRow event : this.eventRepository.findAllById(eventIds)) {
            event.setLastNotifiedAt(at);
            event.setNotifyError(null);
        }
    }

    /** Records why delivery failed, trimmed to the stored column's length. */
    @Transactional
    public void markFailed(Collection<Long> eventIds, String error) {
        String trimmed = error.length() > MAX_ERROR_LENGTH ? error.substring(0, MAX_ERROR_LENGTH) : error;
        for (AlertEventRow event : this.eventRepository.findAllById(eventIds)) {
            event.setNotifyError(trimmed);
        }
    }

    /** Closes every open event of the given rules. */
    @Transactional
    public int closeOpen(Collection<Long> ruleIds, AlertResolveReason reason) {
        if (ruleIds.isEmpty()) {
            return 0;
        }
        return this.eventRepository.closeOpenEvents(ruleIds, Instant.now(), reason);
    }

    /** Closes the open events of some rules on one server, e.g. when it leaves their group. */
    @Transactional
    public int closeOpenForServer(Collection<Long> ruleIds, long serverId, AlertResolveReason reason) {
        if (ruleIds.isEmpty()) {
            return 0;
        }
        return this.eventRepository.closeOpenEventsForServer(ruleIds, serverId, Instant.now(), reason);
    }

    /** Open-alert counts per rule; empty input skips the query. */
    @Transactional(readOnly = true)
    public Map<Long, AlertRuleEventStat> ruleStats(Collection<Long> ruleIds) {
        if (ruleIds.isEmpty()) {
            return Map.of();
        }
        return this.eventRepository.statsByRuleIds(ruleIds).stream()
                .collect(Collectors.toMap(AlertRuleEventStat::ruleId, Function.identity()));
    }

    /** Every event still open, used to restore state after a restart. */
    @Transactional(readOnly = true)
    public List<AlertEventRow> openEvents() {
        return this.eventRepository.findByResolvedAtIsNull();
    }
}
