package cc.fascinated.monitor.metrics.server.model;

import cc.fascinated.monitor.metrics.shared.domain.AlertInfo;
import org.jetbrains.annotations.Nullable;

/**
 * The name, alert metadata, family and metric-name prefix a constant of a {@link VmMetricFamily} enum
 * declares, so every enum stores these once instead of repeating the fields and the family accessors.
 * The prefix is validated here so a constant that does not follow its family's naming convention fails
 * when the enum loads, rather than silently losing its catalog field.
 */
public record VmMetricDescriptor(
        String metricName,
        @Nullable AlertInfo alertInfo,
        MetricFamily metricFamily,
        String metricPrefix
) {
    public VmMetricDescriptor {
        if (!metricName.startsWith(metricPrefix)) {
            throw new IllegalStateException(
                    "Metric %s does not start with its family prefix %s".formatted(metricName, metricPrefix));
        }
    }
}
