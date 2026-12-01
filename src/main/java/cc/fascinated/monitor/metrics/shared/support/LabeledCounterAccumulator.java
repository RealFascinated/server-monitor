package cc.fascinated.monitor.metrics.shared.support;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/** Counters keyed by one label value, such as a route or an outcome. */
public final class LabeledCounterAccumulator {
    private final ConcurrentHashMap<String, AtomicLong> values = new ConcurrentHashMap<>();

    /** Adds one to the counter for a label value. */
    public void increment(String labelKey) {
        add(labelKey, 1);
    }

    /** Adds the delta to the counter for a label value. */
    public void add(String labelKey, long delta) {
        this.values.computeIfAbsent(labelKey, ignored -> new AtomicLong()).addAndGet(delta);
    }

    /** Copy of the current counts, safe to iterate while recording continues. */
    public Map<String, Long> snapshot() {
        ConcurrentHashMap<String, Long> snapshot = new ConcurrentHashMap<>();
        for (Map.Entry<String, AtomicLong> entry : this.values.entrySet()) {
            snapshot.put(entry.getKey(), entry.getValue().get());
        }
        return snapshot;
    }
}
