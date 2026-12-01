package cc.fascinated.monitor.alert.preview;

import cc.fascinated.monitor.metrics.shared.domain.AlertInfo;
import cc.fascinated.monitor.metrics.shared.domain.AlertOperator;
import cc.fascinated.monitor.metrics.shared.domain.AlertUnit;
import cc.fascinated.monitor.metrics.server.model.MetricFamily;
import cc.fascinated.monitor.metrics.server.model.VmGaugeSeries;

import java.util.List;

/** One metric a rule can target, with its default comparison, threshold and label keys. */
public record AlertMetricResponse(
        String metric,
        String label,
        AlertUnit unit,
        AlertOperator defaultOperator,
        double defaultThreshold,
        String group,
        List<String> labelKeys
) {

    /** Builds the metric entry from its series, alert metadata and family. */
    public static AlertMetricResponse from(VmGaugeSeries series, AlertInfo info, MetricFamily family) {
        return new AlertMetricResponse(series.metricName(), info.label(), info.unit(), info.operator(), info.threshold(),
                family == null ? "host" : family.section().jsonKey(),
                family == null ? List.of() : List.of(family.identityLabels()));
    }
}
