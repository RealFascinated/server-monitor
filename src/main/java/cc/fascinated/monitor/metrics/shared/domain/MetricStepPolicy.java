package cc.fascinated.monitor.metrics.shared.domain;

import lombok.experimental.UtilityClass;

import java.time.Duration;

/** How coarse a range query's resolution must be so a span returns a bounded number of points. */
@UtilityClass
public class MetricStepPolicy {
    /** Points a dashboard chart may receive for one query. */
    public static final int CHART_MAX_POINTS = 400;
    private static final long MIN_STEP_SECONDS = 15;
    private static final Duration MIN_SPAN = Duration.ofMinutes(5);
    private static final Duration MAX_SPAN = Duration.ofDays(730);
    private static final long[] NICE_STEP_SECONDS = {
            15, 30, 60, 120, 300, 900, 1800, 3600, 7200, 21600, 86400, 172800
    };

    /** Shortest window a client may request. */
    public static Duration minSpan() {
        return MIN_SPAN;
    }

    /** Longest window a client may request. */
    public static Duration maxSpan() {
        return MAX_SPAN;
    }

    /**
     * The finest step that keeps {@code span} within {@code maxPoints} points and is no finer than the minimum
     * resolution or {@code requestedSeconds}.
     *
     * @param requestedSeconds the caller's preferred step, or 0 for none
     */
    public static long stepSeconds(Duration span, int maxPoints, long requestedSeconds) {
        long pointsStep = (span.getSeconds() + maxPoints - 1) / maxPoints;
        return Math.max(Math.max(MIN_STEP_SECONDS, requestedSeconds), pointsStep);
    }

    /** {@link #stepSeconds} rounded up to a round step, so chart grids line up across ranges. */
    public static Duration stepFor(Duration span) {
        long targetStep = stepSeconds(span, CHART_MAX_POINTS, 0);
        for (long nice : NICE_STEP_SECONDS) {
            if (nice >= targetStep) {
                return Duration.ofSeconds(nice);
            }
        }
        return Duration.ofSeconds(NICE_STEP_SECONDS[NICE_STEP_SECONDS.length - 1]);
    }
}
