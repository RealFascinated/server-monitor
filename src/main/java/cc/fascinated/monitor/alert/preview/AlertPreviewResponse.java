package cc.fascinated.monitor.alert.preview;

import cc.fascinated.monitor.metrics.shared.domain.AlertUnit;

import java.util.List;
import java.util.Map;

/** Result of evaluating a draft rule: the series it matches and where it would have fired. */
public record AlertPreviewResponse(
        AlertUnit unit,
        long from,
        long to,
        int stepSeconds,
        List<PreviewSeries> series,
        int firingCount,
        boolean truncated
) {
    /** One matched series with its values and the intervals the rule would have fired over. */
    public record PreviewSeries(
            Map<String, String> labels,
            List<Long> timestamps,
            List<Double> values,
            List<Interval> firing
    ) {}

    /** A stretch where the draft rule would have been firing. */
    public record Interval(long from, long to, boolean ongoing, double peak) {}
}
