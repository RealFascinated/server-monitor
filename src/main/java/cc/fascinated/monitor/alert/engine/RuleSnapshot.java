package cc.fascinated.monitor.alert.model;

import cc.fascinated.monitor.alert.rule.AlertRuleRow;
import cc.fascinated.monitor.metrics.shared.domain.AlertSeverity;
import cc.fascinated.monitor.metrics.shared.domain.TemperatureUnit;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.Set;

/** Immutable view of a rule, safe to share with the ingest threads. */
public record RuleSnapshot(
        long id,
        long userId,
        @Nullable String name,
        String metric,
        Map<String, String> labelFilter,
        RuleSpec spec,
        AlertSeverity severity,
        @Nullable Integer repeatIntervalSeconds,
        Set<Long> destinationIds,
        TemperatureUnit temperatureUnit
) {

    /**
     * {@code destinationIds} are the destinations of the rule's group and {@code temperatureUnit} is the owner's
     * preference, both resolved at cache load so the ingest thread never reads them from the database.
     */
    public static RuleSnapshot from(AlertRuleRow row, Set<Long> destinationIds, TemperatureUnit temperatureUnit) {
        return new RuleSnapshot(
                row.getId(),
                row.getUserId(),
                row.getName(),
                row.getMetric(),
                row.getLabelFilter() == null ? Map.of() : Map.copyOf(row.getLabelFilter()),
                new RuleSpec(row.getOperator(), row.getThreshold(), row.getRecoveryThreshold(), row.getWindowSeconds()),
                row.getSeverity(),
                row.getRepeatIntervalSeconds(),
                destinationIds,
                temperatureUnit
        );
    }

    /** True when the labels pass every filter the snapshot carries. */
    public boolean matches(Map<String, String> labels) {
        for (Map.Entry<String, String> filter : this.labelFilter.entrySet()) {
            if (!filter.getValue().equals(labels.get(filter.getKey()))) {
                return false;
            }
        }
        return true;
    }
}
