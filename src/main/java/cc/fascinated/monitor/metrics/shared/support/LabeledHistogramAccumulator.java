package cc.fascinated.monitor.metrics.shared.support;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Histograms keyed by one label value, each created on first observation. */
public final class LabeledHistogramAccumulator {
    private final double[] buckets;
    private final ConcurrentHashMap<String, HistogramAccumulator> histograms = new ConcurrentHashMap<>();

    public LabeledHistogramAccumulator(double[] buckets) {
        this.buckets = buckets;
    }

    /** Records one observation against a label value. */
    public void observe(String labelKey, double value) {
        this.histograms.computeIfAbsent(labelKey, ignored -> new HistogramAccumulator(this.buckets)).observe(value);
    }

    /** Copy of the histograms by label value, so they can be serialised safely. */
    public Map<String, HistogramAccumulator> snapshot() {
        return Map.copyOf(this.histograms);
    }
}
