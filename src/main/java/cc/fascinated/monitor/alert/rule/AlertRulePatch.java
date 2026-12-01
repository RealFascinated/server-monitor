package cc.fascinated.monitor.alert.rule;

import cc.fascinated.monitor.metrics.shared.domain.AlertOperator;
import cc.fascinated.monitor.metrics.shared.domain.AlertSeverity;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/**
 * A partial rule edit: a null field keeps the rule's current value. The service merges it onto the stored rule
 * inside one transaction so concurrent edits cannot overwrite each other with stale values.
 *
 * @param name                  an empty string removes the name
 * @param repeatIntervalSeconds 0 stops repeat notifications
 */
public record AlertRulePatch(
        @Nullable String name,
        @Nullable String metric,
        @Nullable Map<String, String> labelFilter,
        @Nullable AlertOperator operator,
        @Nullable Double threshold,
        @Nullable Double recoveryThreshold,
        @Nullable Integer windowSeconds,
        @Nullable AlertSeverity severity,
        @Nullable Integer repeatIntervalSeconds,
        @Nullable Boolean enabled
) {}
