package cc.fascinated.monitor.metrics.server.model;

import cc.fascinated.monitor.metrics.shared.domain.AlertInfo;
import cc.fascinated.monitor.metrics.vm.write.MetricWriteContext;
import org.jetbrains.annotations.Nullable;

/** A single gauge series that knows its metric name and can write a sample into a scrape payload. */
public interface VmGaugeSeries {
    /** Metric name this series is stored under. */
    String metricName();

    /** Alerting metadata, or null when users cannot alert on this series. */
    @Nullable
    default AlertInfo alertInfo() {
        return null;
    }

    /** Writes one sample of this series with the value in the context's current label set. */
    default void write(MetricWriteContext ctx, double value) {
        ctx.gauge(this.metricName(), value);
    }

    /** Writes one sample of this series with the value in the context's current label set. */
    default void write(MetricWriteContext ctx, long value) {
        ctx.gauge(this.metricName(), value);
    }

    /** Writes the sample only when the value is present, leaving a gap for metrics the host did not report. */
    default void writeNullable(MetricWriteContext ctx, Double value) {
        if (value != null) {
            write(ctx, value);
        }
    }

    /** Writes the sample only when the value is present, leaving a gap for metrics the host did not report. */
    default void writeNullable(MetricWriteContext ctx, Long value) {
        if (value != null) {
            write(ctx, value);
        }
    }
}
