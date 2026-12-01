package cc.fascinated.monitor.metrics.server.model;

import cc.fascinated.monitor.metrics.vm.write.MetricWriteContext;

import java.util.function.Function;

/**
 * A gauge series that knows how to read its own value from the agent payload record it comes from, so
 * adding a metric is one enum constant instead of a constant plus a separate write line.
 *
 * @param <T> payload record the value is read from
 */
public interface ExtractedSeries<T> extends VmGaugeSeries {
    /** Reads this series' value from the payload; null when the agent did not report it. */
    Function<T, Number> extractor();

    /** Writes every series of a family from one payload record, skipping values the agent left out. */
    static <T> void writeAll(MetricWriteContext ctx, ExtractedSeries<T>[] series, T payload) {
        for (ExtractedSeries<T> entry : series) {
            entry.writeValue(ctx, entry.extractor().apply(payload));
        }
    }
}
