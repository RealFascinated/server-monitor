package cc.fascinated.monitor.metrics.shared.domain;

import cc.fascinated.monitor.common.exception.impl.BadRequestException;

import java.time.Duration;
import java.time.Instant;

/** A requested metrics window: its bounds and the resolution the response is sampled at. */
public record MetricQueryWindow(Instant from, Instant to, Duration step) {
    /**
     * Parses and validates raw epoch-second bounds, clamping the end to now and picking a step that keeps the point count bounded.
     */
    public static MetricQueryWindow parse(long fromEpoch, long toEpoch) {
        Instant from = Instant.ofEpochSecond(fromEpoch);
        Instant to = Instant.ofEpochSecond(toEpoch);
        Instant now = Instant.now();
        Instant clampedTo = to.isAfter(now) ? now : to;
        if (!from.isBefore(clampedTo)) {
            throw new BadRequestException("from must be before to");
        }
        Duration span = Duration.between(from, clampedTo);
        if (span.compareTo(MetricStepPolicy.minSpan()) < 0) {
            throw new BadRequestException("Metric window must be at least 5 minutes");
        }
        if (span.compareTo(MetricStepPolicy.maxSpan()) > 0) {
            throw new BadRequestException("Metric window must be at most 2 years");
        }
        return new MetricQueryWindow(from, clampedTo, MetricStepPolicy.stepFor(span));
    }

    /** Resolution of the window in seconds. */
    public long stepSeconds() {
        return this.step.getSeconds();
    }

    /** Duration covered by the window. */
    public Duration span() {
        return Duration.between(this.from, this.to);
    }

    /** Start of the window in epoch seconds. */
    public long fromEpoch() {
        return this.from.getEpochSecond();
    }

    /** End of the window in epoch seconds. */
    public long toEpoch() {
        return this.to.getEpochSecond();
    }
}
