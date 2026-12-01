package cc.fascinated.monitor.metrics.server.series;

import cc.fascinated.monitor.metrics.shared.domain.AlertInfo;
import cc.fascinated.monitor.metrics.shared.domain.AlertOperator;
import cc.fascinated.monitor.metrics.shared.domain.AlertUnit;
import cc.fascinated.monitor.metrics.server.model.MetricFamily;
import cc.fascinated.monitor.metrics.server.model.VmMetricDescriptor;
import cc.fascinated.monitor.metrics.server.model.VmMetricFamily;
import cc.fascinated.monitor.metrics.vm.write.MetricWriteContext;
import cc.fascinated.monitor.agent.payload.TemperatureMetric;
import lombok.Getter;
import lombok.experimental.Accessors;
import org.jetbrains.annotations.Nullable;

/** Host temperature readings from each hwmon sensor. */
@Getter
@Accessors(fluent = true)
public enum TemperatureSeries implements VmMetricFamily {
    CELSIUS("monitor_host_temperature_celsius",
            AlertInfo.of("Temperature", AlertUnit.TEMPERATURE, AlertOperator.MORE_THAN, 85));

    private final VmMetricDescriptor descriptor;

    TemperatureSeries(String metricName) {
        this(metricName, null);
    }

    TemperatureSeries(String metricName, @Nullable AlertInfo alertInfo) {
        this.descriptor = new VmMetricDescriptor(metricName, alertInfo, MetricFamily.TEMPERATURE, "monitor_host_");
    }

    /** Writes one sensor's reading in Celsius. */
    public static void write(MetricWriteContext ctx, TemperatureMetric reading) {
        MetricWriteContext labeled = ctx.withLabel("sensor", reading.sensor());
        CELSIUS.write(labeled, reading.celsius());
    }
}
