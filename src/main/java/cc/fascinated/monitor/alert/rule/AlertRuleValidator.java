package cc.fascinated.monitor.alert.rule;

import cc.fascinated.monitor.alert.model.RuleSpec;
import cc.fascinated.monitor.common.exception.impl.BadRequestException;
import cc.fascinated.monitor.alert.model.MonitorAlertProperties;
import cc.fascinated.monitor.metrics.shared.domain.AlertInfo;
import cc.fascinated.monitor.metrics.shared.domain.AlertOperator;
import cc.fascinated.monitor.metrics.server.catalog.QueryableMetrics;
import cc.fascinated.monitor.metrics.server.catalog.VmMetricCatalog;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Checks the evaluation part of a rule, shared by rule create/update and the preview endpoint. */
@Component
public class AlertRuleValidator {
    public static final int MIN_WINDOW_SECONDS = 10;

    private final MonitorAlertProperties properties;

    public AlertRuleValidator(MonitorAlertProperties properties) {
        this.properties = properties;
    }

    /** The normalised, validated evaluation part of a rule. */
    public record Definition(String metric, Map<String, String> labelFilter, RuleSpec spec) {}

    /** Checks a rule definition against the alertable metrics and returns its normalised form. */
    public Definition validate(String metric, @Nullable Map<String, String> labelFilter, AlertOperator operator,
                               double threshold, @Nullable Double recoveryThreshold, @Nullable Integer windowSeconds) {
        requireAlertable(metric);
        Map<String, String> filter = validateLabelFilter(metric, labelFilter);
        if (!Double.isFinite(threshold)) {
            throw new BadRequestException("Threshold must be a finite number");
        }
        if (recoveryThreshold != null) {
            if (!Double.isFinite(recoveryThreshold)) {
                throw new BadRequestException("Recovery threshold must be a finite number");
            }
            boolean wrongSide = operator == AlertOperator.MORE_THAN
                    ? recoveryThreshold > threshold
                    : recoveryThreshold < threshold;
            if (wrongSide) {
                throw new BadRequestException(operator == AlertOperator.MORE_THAN
                        ? "Recovery threshold must not be above the threshold"
                        : "Recovery threshold must not be below the threshold");
            }
        }
        AlertInfo.Constraints constraints = VmMetricCatalog.alertInfoOf(metric).constraints();
        requireWithinConstraints(constraints, operator, threshold);
        int window = windowSeconds == null ? 0 : windowSeconds;
        if (!constraints.supportsWindow()) {
            window = 0;
            recoveryThreshold = null;
        } else if (window != 0 && (window < MIN_WINDOW_SECONDS || window > this.properties.getMaxWindow().toSeconds())) {
            throw new BadRequestException("Window must be off or between %d seconds and %d seconds".formatted(
                    MIN_WINDOW_SECONDS, this.properties.getMaxWindow().toSeconds()));
        }
        return new Definition(metric, filter, new RuleSpec(operator, threshold, recoveryThreshold, window));
    }

    private static void requireWithinConstraints(AlertInfo.Constraints constraints, AlertOperator operator, double threshold) {
        boolean wrongOperator = constraints.fixedOperator() != null && operator != constraints.fixedOperator();
        boolean tooLow = constraints.thresholdAbove() != null && threshold <= constraints.thresholdAbove();
        boolean tooHigh = constraints.thresholdAtMost() != null && threshold > constraints.thresholdAtMost();
        if (wrongOperator || tooLow || tooHigh) {
            throw new BadRequestException("This metric needs operator %s and a threshold above %s and at most %s".formatted(
                    constraints.fixedOperator() == null ? "any" : constraints.fixedOperator(),
                    constraints.thresholdAbove() == null ? "-infinity" : constraints.thresholdAbove(),
                    constraints.thresholdAtMost() == null ? "infinity" : constraints.thresholdAtMost()));
        }
    }

    /**
     * The single gate for "can this metric be alerted on", shared by rules, previews and the series lookup, for
     * the dashboard and for MCP clients. The message separates a metric that can be queried but not alerted on
     * from one that does not exist, and says where to find valid ids.
     */
    public void requireAlertable(String metric) {
        if (VmMetricCatalog.alertable().containsKey(metric)) {
            return;
        }
        String problem = QueryableMetrics.contains(metric)
                ? "\"%s\" can be queried but not alerted on" : "Unknown metric \"%s\"";
        throw new BadRequestException((problem + ". Use list_metrics and pick a metric with alertable=true")
                .formatted(metric));
    }

    private Map<String, String> validateLabelFilter(String metric, @Nullable Map<String, String> labelFilter) {
        if (labelFilter == null || labelFilter.isEmpty()) {
            return Map.of();
        }
        List<String> allowed = VmMetricCatalog.identityLabelsOf(metric);
        if (labelFilter.size() > this.properties.getMaxLabelFilters()) {
            throw new BadRequestException("At most %d series filters are allowed".formatted(this.properties.getMaxLabelFilters()));
        }
        Map<String, String> normalised = new TreeMap<>();
        for (Map.Entry<String, String> entry : labelFilter.entrySet()) {
            if (!allowed.contains(entry.getKey())) {
                throw new BadRequestException("Metric \"%s\" cannot be filtered by \"%s\"".formatted(metric, entry.getKey()));
            }
            String value = entry.getValue();
            if (value == null || value.isBlank() || value.length() > this.properties.getMaxLabelValueLength()) {
                throw new BadRequestException("Series filter \"%s\" needs a value of up to %d characters".formatted(
                        entry.getKey(), this.properties.getMaxLabelValueLength()));
            }
            normalised.put(entry.getKey(), value);
        }
        return Map.copyOf(normalised);
    }
}
