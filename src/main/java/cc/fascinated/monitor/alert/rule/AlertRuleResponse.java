package cc.fascinated.monitor.alert.rule;

import cc.fascinated.monitor.alert.event.AlertRuleEventStat;
import cc.fascinated.monitor.metrics.shared.domain.AlertInfo;
import cc.fascinated.monitor.metrics.shared.domain.AlertOperator;
import cc.fascinated.monitor.metrics.shared.domain.AlertSeverity;
import cc.fascinated.monitor.metrics.shared.domain.AlertUnit;
import cc.fascinated.monitor.metrics.server.catalog.VmMetricCatalog;
import org.jetbrains.annotations.Nullable;

import java.time.Instant;
import java.util.Map;

/** A rule as the UI shows it, with its metric label and its open-alert counts. */
public record AlertRuleResponse(
        long id,
        long groupId,
        String groupName,
        @Nullable String name,
        String metric,
        String metricLabel,
        AlertUnit unit,
        Map<String, String> labelFilter,
        AlertOperator operator,
        double threshold,
        @Nullable Double recoveryThreshold,
        int windowSeconds,
        AlertSeverity severity,
        @Nullable Integer repeatIntervalSeconds,
        boolean enabled,
        Instant createdAt,
        long firingCount,
        long silencedCount,
        @Nullable Instant lastFiredAt
) {

    /** Builds the response from the stored rule, its group name and its event statistics. */
    public static AlertRuleResponse from(AlertRuleRow row, String groupName, @Nullable AlertRuleEventStat stat) {
        AlertInfo info = VmMetricCatalog.alertInfoOf(row.getMetric());
        return new AlertRuleResponse(row.getId(), row.getGroupId(), groupName,
                row.getName(), row.getMetric(), info.label(), info.unit(), row.getLabelFilter(), row.getOperator(),
                row.getThreshold(), row.getRecoveryThreshold(), row.getWindowSeconds(), row.getSeverity(),
                row.getRepeatIntervalSeconds(), row.isEnabled(), row.getCreatedAt(),
                stat == null ? 0 : stat.firingCount(),
                stat == null ? 0 : stat.silencedCount(), stat == null ? null : stat.lastFiredAt());
    }
}
