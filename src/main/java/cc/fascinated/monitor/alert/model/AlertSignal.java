package cc.fascinated.monitor.alert.model;

import cc.fascinated.monitor.alert.destination.AlertNotification;
import cc.fascinated.monitor.alert.event.AlertResolveReason;
import org.jetbrains.annotations.Nullable;

import java.time.Instant;
import java.util.Set;

/**
 * A state change handed from the evaluator to the dispatcher. A signal without a notification closes the
 * open event silently (the series vanished or the rule changed).
 */
public record AlertSignal(
        AlertTransition transition,
        long ruleId,
        long serverId,
        String seriesKey,
        Set<Long> destinationIds,
        double peakValue,
        Instant at,
        @Nullable AlertResolveReason resolveReason,
        @Nullable AlertNotification notification
) {}
