package cc.fascinated.monitor.alert.engine;

import cc.fascinated.monitor.server.event.ServerMemberAddedEvent;
import cc.fascinated.monitor.server.event.ServerMemberRemovedEvent;
import cc.fascinated.monitor.server.event.ServerStatusChangedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Feeds server lifecycle events into the alert engine. The listeners are synchronous, so they run on the
 * publisher's thread and, for member events, inside its transaction.
 */
@Component
public class AlertServerEventListener {
    private final AlertEvaluator evaluator;
    private final AlertStateService stateService;

    /**
     * Creates the listener around the engine services it drives.
     */
    public AlertServerEventListener(AlertEvaluator evaluator, AlertStateService stateService) {
        this.evaluator = evaluator;
        this.stateService = stateService;
    }

    /** Evaluates the server's "server offline" rules for the new status. */
    @EventListener
    public void onStatusChanged(ServerStatusChangedEvent event) {
        this.evaluator.onStatusChange(event.serverId(), event.up());
    }

    /** Adds the new member's servers to their auto-add groups. */
    @EventListener
    public void onMemberAdded(ServerMemberAddedEvent event) {
        this.stateService.onMemberAdded(event.serverId(), event.userId());
    }

    /** Removes the former member from the groups that held the server and closes their alerts for it. */
    @EventListener
    public void onMemberRemoved(ServerMemberRemovedEvent event) {
        this.stateService.onMemberRemoved(event.serverId(), event.userId());
    }
}
