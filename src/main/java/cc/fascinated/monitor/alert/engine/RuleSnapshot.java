package cc.fascinated.monitor.alert.engine;

import cc.fascinated.monitor.alert.model.RuleSpec;
import cc.fascinated.monitor.alert.rule.AlertRuleDefinition;
import cc.fascinated.monitor.alert.rule.AlertRuleRow;
import cc.fascinated.monitor.metrics.shared.domain.AlertSeverity;
import cc.fascinated.monitor.user.preference.TemperatureUnit;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.Set;

/** Immutable view of a rule, safe to share with the ingest threads. */
public record RuleSnapshot(
        long id,
        long userId,
        AlertRuleDefinition definition,
        Set<Long> destinationIds,
        TemperatureUnit temperatureUnit
) {

    /**
     * {@code destinationIds} are the destinations of the rule's group and {@code temperatureUnit} is the owner's
     * preference, both resolved at cache load so the ingest thread never reads them from the database.
     */
    public static RuleSnapshot from(AlertRuleRow row, Set<Long> destinationIds, TemperatureUnit temperatureUnit) {
        return new RuleSnapshot(row.getId(), row.getUserId(), row.definition(), destinationIds, temperatureUnit);
    }

    /** The rule's name, null when it has none. */
    @Nullable
    public String name() {
        return this.definition.name();
    }

    /** The metric the rule watches. */
    public String metric() {
        return this.definition.metric();
    }

    /** The comparison, thresholds and window. */
    public RuleSpec spec() {
        return this.definition.spec();
    }

    /** Colour and label of the rule's notifications. */
    public AlertSeverity severity() {
        return this.definition.severity();
    }

    /** Seconds between reminders while firing, null for none. */
    @Nullable
    public Integer repeatIntervalSeconds() {
        return this.definition.repeatIntervalSeconds();
    }

    /** True when the labels pass every filter the snapshot carries. */
    public boolean matches(Map<String, String> labels) {
        for (Map.Entry<String, String> filter : this.definition.labelFilter().entrySet()) {
            if (!filter.getValue().equals(labels.get(filter.getKey()))) {
                return false;
            }
        }
        return true;
    }
}
