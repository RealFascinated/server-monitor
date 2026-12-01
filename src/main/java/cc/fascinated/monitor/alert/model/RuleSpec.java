package cc.fascinated.monitor.alert.model;

import cc.fascinated.monitor.metrics.shared.domain.AlertOperator;
import org.jetbrains.annotations.Nullable;

/** The part of a rule the state machine needs. */
public record RuleSpec(AlertOperator operator, double threshold, @Nullable Double recoveryThreshold, int windowSeconds) {

    /** Threshold a firing alert must cross back over, which defaults to the firing threshold. */
    public double effectiveRecoveryThreshold() {
        return this.recoveryThreshold != null ? this.recoveryThreshold : this.threshold;
    }
}
