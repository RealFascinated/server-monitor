package cc.fascinated.monitor.metrics.vm.assembler;

import cc.fascinated.monitor.metrics.shared.domain.MetricQueryWindow;
import cc.fascinated.monitor.metrics.vm.query.VmSample;
import cc.fascinated.monitor.metrics.vm.query.VmTimeSeries;
import lombok.Getter;
import lombok.experimental.Accessors;

import java.util.ArrayList;
import java.util.List;

/** Evenly spaced timestamps that every series in one dashboard response is aligned onto. */
@Getter
@Accessors(fluent = true)
public final class MetricTimeGrid {
    private final List<Long> timestamps;
    private final long stepSeconds;
    private final long gridStart;

    private MetricTimeGrid(List<Long> timestamps, long stepSeconds, long gridStart) {
        this.timestamps = timestamps;
        this.stepSeconds = stepSeconds;
        this.gridStart = gridStart;
    }

    /** Builds the grid from a query window's range and step. */
    public static MetricTimeGrid from(MetricQueryWindow window) {
        long step = window.stepSeconds();
        long start = window.from().getEpochSecond();
        long end = window.to().getEpochSecond();
        start -= start % step;
        List<Long> timestamps = new ArrayList<>();
        for (long timestamp = start; timestamp <= end; timestamp += step) {
            timestamps.add(timestamp);
        }
        return new MetricTimeGrid(timestamps, step, start);
    }

    /** Projects a VictoriaMetrics series onto the grid, leaving null where it has no sample. */
    public List<Double> align(VmTimeSeries series) {
        List<Double> values = new ArrayList<>(this.timestamps.size());
        for (int index = 0; index < this.timestamps.size(); index++) {
            values.add(null);
        }

        for (VmSample sample : series.samples()) {
            long timestamp = sample.timestamp().getEpochSecond();
            if (timestamp < this.gridStart) {
                continue;
            }

            int index = (int) ((timestamp - this.gridStart) / this.stepSeconds);
            if (index < 0 || index >= values.size()) {
                continue;
            }

            double value = sample.value();
            if (Double.isFinite(value)) {
                values.set(index, value);
            }
        }

        return values;
    }
}
