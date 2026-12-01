package cc.fascinated.monitor.metrics.shared.support;

import java.util.concurrent.atomic.AtomicLong;

/** Thread-safe monotonic counter behind the platform metrics. */
public final class CounterAccumulator {
    private final AtomicLong value = new AtomicLong();

    /** Adds one to the counter. */
    public void increment() {
        this.value.incrementAndGet();
    }

    /** Adds the given delta, which callers keep non-negative so the counter stays monotonic. */
    public void add(long delta) {
        this.value.addAndGet(delta);
    }

    /** Current count. */
    public long get() {
        return this.value.get();
    }
}
