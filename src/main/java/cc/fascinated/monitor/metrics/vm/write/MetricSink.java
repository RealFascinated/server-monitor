package cc.fascinated.monitor.metrics.vm.write;

import java.util.Map;

/** Observes every gauge written through a {@link MetricWriteContext}, with its merged labels (including server_id). */
@FunctionalInterface
public interface MetricSink {
    /** Receives each written sample so callers can react to it, such as building a live dashboard. */
    void accept(String metricName, double value, Map<String, String> labels);
}
