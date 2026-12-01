package cc.fascinated.monitor.alert.rule;

import cc.fascinated.monitor.alert.model.RuleSpec;
import cc.fascinated.monitor.metrics.shared.domain.AlertSeverity;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/**
 * Everything a user can edit on a rule. The part that decides what an open alert means lives in
 * {@link Evaluation}, so whether an edit must reset alert state is plain record equality: a field added there is
 * compared automatically, and a field added here is notification-only by construction.
 *
 * @param name                  null when the rule has no name
 * @param repeatIntervalSeconds null to notify only when the alert fires and resolves
 */
public record AlertRuleDefinition(
        @Nullable String name,
        Evaluation evaluation,
        AlertSeverity severity,
        @Nullable Integer repeatIntervalSeconds,
        boolean enabled
) {

    /** What is measured and when it counts as firing; editing any of it changes what open alerts mean. */
    public record Evaluation(String metric, Map<String, String> labelFilter, RuleSpec spec) {}

    /** The metric the rule watches. */
    public String metric() {
        return this.evaluation.metric();
    }

    /** The series labels a sample must carry to be checked. */
    public Map<String, String> labelFilter() {
        return this.evaluation.labelFilter();
    }

    /** The comparison, thresholds and window. */
    public RuleSpec spec() {
        return this.evaluation.spec();
    }

    /** True when {@code other} changes what this rule's open alerts mean, or turns the rule off. */
    public boolean invalidatesStateOf(AlertRuleDefinition other) {
        return !this.evaluation.equals(other.evaluation) || !other.enabled;
    }

    /** This definition with the fields the patch sets replaced; a null patch field keeps the current value. */
    public AlertRuleDefinition merge(AlertRulePatch patch) {
        RuleSpec current = spec();
        RuleSpec spec = new RuleSpec(
                patch.operator() != null ? patch.operator() : current.operator(),
                patch.threshold() != null ? patch.threshold() : current.threshold(),
                patch.recoveryThreshold() != null ? patch.recoveryThreshold() : current.recoveryThreshold(),
                patch.windowSeconds() != null ? patch.windowSeconds() : current.windowSeconds());
        Integer repeat = patch.repeatIntervalSeconds() == null ? this.repeatIntervalSeconds
                : patch.repeatIntervalSeconds() == 0 ? null : patch.repeatIntervalSeconds();
        return new AlertRuleDefinition(
                patch.name() != null ? patch.name() : this.name,
                new Evaluation(
                        patch.metric() != null ? patch.metric() : metric(),
                        patch.labelFilter() != null ? patch.labelFilter() : labelFilter(),
                        spec),
                patch.severity() != null ? patch.severity() : this.severity,
                repeat,
                patch.enabled() != null ? patch.enabled() : this.enabled);
    }
}
