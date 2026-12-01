package cc.fascinated.monitor.metrics.shared.domain;

import org.jetbrains.annotations.Nullable;

/**
 * Alerting metadata a gauge series carries: its friendly name, unit and the condition the rule builder
 * suggests. A series with no AlertInfo cannot be alerted on. {@code defaultRule} marks the series that get
 * an account-wide rule when a user is created. {@code constraints} narrows what a rule on the series may be
 * (e.g. server status only supports "below" a threshold in (0, 1] and no averaging window).
 */
public record AlertInfo(
        String label,
        AlertUnit unit,
        AlertOperator operator,
        double threshold,
        @Nullable DefaultRule defaultRule,
        Constraints constraints
) {

    /**
     * Limits on a rule for one series. {@code fixedOperator} forces the operator when set, a threshold must be
     * above {@code thresholdAbove} (exclusive) and at most {@code thresholdAtMost} (inclusive) when those are
     * set, and a series that does not {@code supportsWindow} only evaluates single samples.
     */
    public record Constraints(
            @Nullable AlertOperator fixedOperator,
            @Nullable Double thresholdAbove,
            @Nullable Double thresholdAtMost,
            boolean supportsWindow
    ) {
        public static final Constraints NONE = new Constraints(null, null, null, true);
    }

    /** Default rule (evaluation window and severity) applied when a user first switches alerting on for a series. */
    public record DefaultRule(int windowSeconds, AlertSeverity severity) {}

    /** Alert metadata for a series that has no default rule and no constraint on its threshold. */
    public static AlertInfo of(String label, AlertUnit unit, AlertOperator operator, double threshold) {
        return new AlertInfo(label, unit, operator, threshold, null, Constraints.NONE);
    }

    /** Copy of this metadata with the limits a rule on this series must stay inside. */
    public AlertInfo constrainedTo(Constraints constraints) {
        return new AlertInfo(this.label, this.unit, this.operator, this.threshold, this.defaultRule, constraints);
    }

    /** Copy of this metadata that pre-fills the given window and severity for newly created rules. */
    public AlertInfo asDefault(int windowSeconds, AlertSeverity severity) {
        return new AlertInfo(this.label, this.unit, this.operator, this.threshold, new DefaultRule(windowSeconds, severity),
                this.constraints);
    }
}
