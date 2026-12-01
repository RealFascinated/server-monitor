package cc.fascinated.monitor.alert.engine;

import cc.fascinated.monitor.server.domain.ServerRepository;
import cc.fascinated.monitor.server.domain.ServerRow;
import cc.fascinated.monitor.server.domain.ServerStatus;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Periodic alert housekeeping: re-asserts the offline status of servers already offline, closes series that
 * stopped reporting and sends repeat reminders. The status flip itself is delivered by
 * {@link AlertEvaluator#onStatusChange}; the re-assertion only covers rules that start applying to a server that
 * is already offline (new rule, membership change, restart) and keeps its state from going stale.
 */
@Slf4j
@Component
public class AlertStateSweeper {
    private final AlertEvaluator evaluator;
    private final ServerRepository serverRepository;

    public AlertStateSweeper(AlertEvaluator evaluator, ServerRepository serverRepository) {
        this.evaluator = evaluator;
        this.serverRepository = serverRepository;
    }

    /**
     * Re-asserts {@code monitor_server_up = 0} for every offline server (skipping any that came back since the
     * query), then lets the evaluator close series that stopped reporting, drop idle state and send reminders.
     */
    @Scheduled(fixedDelayString = "${monitor.metrics.refresh-interval}")
    public void sweep() {
        try {
            long nowMillis = System.currentTimeMillis();
            for (ServerRow server : this.serverRepository.findByStatus(ServerStatus.OFFLINE)) {
                if (this.serverRepository.findStatusById(server.getId()).orElse(null) == ServerStatus.OFFLINE) {
                    this.evaluator.onStatusChange(server.getId(), false);
                }
            }
            this.evaluator.sweep(nowMillis);
        } catch (RuntimeException ex) {
            log.error("Alert sweep failed", ex);
        }
    }
}
