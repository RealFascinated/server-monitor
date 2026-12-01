package cc.fascinated.monitor.metrics.server.model;

import cc.fascinated.monitor.metrics.shared.domain.AlertInfo;
import org.jetbrains.annotations.Nullable;

/**
 * A gauge series that belongs to one catalog family. Every implementing enum holds a single
 * {@link VmMetricDescriptor}; the defaults below expose it as the series and family metadata.
 */
public interface VmMetricFamily extends VmGaugeSeries {
    /** Descriptor holding this series' name, alert metadata, family and prefix. */
    VmMetricDescriptor descriptor();

    @Override
    default String metricName() {
        return descriptor().metricName();
    }

    @Override
    @Nullable
    default AlertInfo alertInfo() {
        return descriptor().alertInfo();
    }

    /** Family this series belongs to, taken from its descriptor. */
    default MetricFamily metricFamily() {
        return descriptor().metricFamily();
    }

    /** Metric name prefix shared by the family, used to group and filter series. */
    default String metricPrefix() {
        return descriptor().metricPrefix();
    }
}
