package cc.fascinated.monitor.metrics.platform.collector;

import cc.fascinated.monitor.metrics.vm.write.PrometheusWriteContext;

/** A source of platform metrics that the pusher asks to write its gauges on every push. */
public interface PlatformMetricsCollector {
    /** Writes this collector's metrics for the current moment. */
    void write(PrometheusWriteContext ctx);
}
