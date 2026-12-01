package cc.fascinated.monitor.metrics.server.series;

import cc.fascinated.monitor.metrics.shared.domain.AlertInfo;
import cc.fascinated.monitor.metrics.shared.domain.AlertOperator;
import cc.fascinated.monitor.metrics.shared.domain.AlertUnit;
import cc.fascinated.monitor.metrics.server.model.ExtractedSeries;
import cc.fascinated.monitor.metrics.server.model.MetricFamily;
import cc.fascinated.monitor.metrics.server.model.VmMetricDescriptor;
import cc.fascinated.monitor.metrics.server.model.VmMetricFamily;
import cc.fascinated.monitor.metrics.vm.write.MetricWriteContext;
import cc.fascinated.monitor.server.ingest.payload.TemperatureMetric;
import lombok.Getter;
import lombok.experimental.Accessors;
import org.jetbrains.annotations.Nullable;

import java.util.function.Function;

/** Host temperature readings from each hwmon sensor. */
@Getter
@Accessors(fluent = true)
public enum TemperatureSeries implements VmMetricFamily, ExtractedSeries<TemperatureMetric> {
    CELSIUS("monitor_host_temperature_celsius",
            AlertInfo.of("Temperature", AlertUnit.TEMPERATURE, AlertOperator.MORE_THAN, 85), TemperatureMetric::celsius);

    private final VmMetricDescriptor descriptor;
    private final Function<TemperatureMetric, Number> extractor;

    TemperatureSeries(String metricName, Function<TemperatureMetric, Number> extractor) {
        this(metricName, null, extractor);
    }

    TemperatureSeries(String metricName, @Nullable AlertInfo alertInfo, Function<TemperatureMetric, Number> extractor) {
        this.extractor = extractor;
        this.descriptor = new VmMetricDescriptor(metricName, alertInfo, MetricFamily.TEMPERATURE, "monitor_host_");
    }

    /** Writes one sensor's reading in Celsius. */
    public static void write(MetricWriteContext ctx, TemperatureMetric reading) {
        ExtractedSeries.writeAll(ctx.withLabel("sensor", reading.sensor()), values(), reading);
    }
}
