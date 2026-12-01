package cc.fascinated.monitor.alert.event;

import cc.fascinated.monitor.alert.model.AlertResolveReason;
import cc.fascinated.monitor.alert.model.SeriesKeys;
import cc.fascinated.monitor.alert.rule.AlertRuleRow;
import cc.fascinated.monitor.metrics.shared.domain.AlertInfo;
import cc.fascinated.monitor.metrics.shared.domain.AlertOperator;
import cc.fascinated.monitor.metrics.shared.domain.AlertUnit;
import cc.fascinated.monitor.metrics.server.catalog.VmMetricCatalog;
import org.jetbrains.annotations.Nullable;

import java.time.Instant;
import java.util.Map;

/** One alert event as the history shows it, with its rule's comparison and the values it reached. */
public record AlertEventResponse(
        long id,
        long ruleId,
        @Nullable String ruleName,
        String metric,
        String metricLabel,
        AlertUnit unit,
        AlertOperator operator,
        double threshold,
        long serverId,
        @Nullable String serverName,
        Map<String, String> labels,
        Instant startedAt,
        @Nullable Instant resolvedAt,
        @Nullable AlertResolveReason resolveReason,
        double peakValue,
        @Nullable Instant lastNotifiedAt,
        @Nullable String notifyError,
        @Nullable Instant silencedAt,
        @Nullable Double silencedValue
) {

    /** Builds the response from the event, its rule and the server's name. */
    public static AlertEventResponse from(AlertEventRow event, AlertRuleRow rule, @Nullable String serverName) {
        AlertInfo info = VmMetricCatalog.alertInfoOf(rule.getMetric());
        return new AlertEventResponse(event.getId(), event.getRuleId(), rule.getName(), rule.getMetric(), info.label(),
                info.unit(), rule.getOperator(), rule.getThreshold(), event.getServerId(), serverName,
                SeriesKeys.labelsOf(event.getSeriesKey()), event.getStartedAt(), event.getResolvedAt(),
                event.getResolveReason(), event.getPeakValue(), event.getLastNotifiedAt(), event.getNotifyError(),
                event.getSilencedAt(), event.getSilencedValue());
    }
}
