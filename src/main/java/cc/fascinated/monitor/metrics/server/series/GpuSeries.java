package cc.fascinated.monitor.metrics.server.series;

import cc.fascinated.monitor.metrics.shared.domain.AlertInfo;
import cc.fascinated.monitor.metrics.shared.domain.AlertOperator;
import cc.fascinated.monitor.metrics.shared.domain.AlertSeverity;
import cc.fascinated.monitor.metrics.shared.domain.AlertUnit;
import cc.fascinated.monitor.metrics.server.model.ExtractedSeries;
import cc.fascinated.monitor.metrics.server.model.MetricFamily;
import cc.fascinated.monitor.metrics.server.model.VmMetricDescriptor;
import cc.fascinated.monitor.metrics.server.model.VmMetricFamily;
import cc.fascinated.monitor.metrics.vm.write.MetricWriteContext;
import cc.fascinated.monitor.server.ingest.payload.GpuMetric;
import lombok.Getter;
import lombok.experimental.Accessors;
import org.jetbrains.annotations.Nullable;

import java.util.function.Function;

/** Utilisation, memory, temperature and power for each GPU the host exposes. */
@Getter
@Accessors(fluent = true)
public enum GpuSeries implements VmMetricFamily, ExtractedSeries<GpuMetric> {
    USAGE_PERCENT("monitor_gpu_usage_percent",
            AlertInfo.of("GPU usage", AlertUnit.PERCENT, AlertOperator.MORE_THAN, 95), GpuMetric::usagePercent),
    ENCODER_USAGE_PERCENT("monitor_gpu_encoder_usage_percent",
            AlertInfo.of("GPU encoder usage", AlertUnit.PERCENT, AlertOperator.MORE_THAN, 95), GpuMetric::encoderUsagePercent),
    DECODER_USAGE_PERCENT("monitor_gpu_decoder_usage_percent",
            AlertInfo.of("GPU decoder usage", AlertUnit.PERCENT, AlertOperator.MORE_THAN, 95), GpuMetric::decoderUsagePercent),
    MEMORY_USED_BYTES("monitor_gpu_memory_used_bytes", GpuMetric::memoryUsedBytes),
    MEMORY_TOTAL_BYTES("monitor_gpu_memory_total_bytes", GpuMetric::memoryTotalBytes),
    TEMPERATURE_CELSIUS("monitor_gpu_temperature_celsius",
            AlertInfo.of("GPU temperature", AlertUnit.TEMPERATURE, AlertOperator.MORE_THAN, 85), GpuMetric::temperatureCelsius),
    POWER_WATTS("monitor_gpu_power_watts",
            AlertInfo.of("GPU power", AlertUnit.WATTS, AlertOperator.MORE_THAN, 300), GpuMetric::powerWatts);

    private final VmMetricDescriptor descriptor;
    private final Function<GpuMetric, Number> extractor;

    GpuSeries(String metricName, Function<GpuMetric, Number> extractor) {
        this(metricName, null, extractor);
    }

    GpuSeries(String metricName, @Nullable AlertInfo alertInfo, Function<GpuMetric, Number> extractor) {
        this.extractor = extractor;
        this.descriptor = new VmMetricDescriptor(metricName, alertInfo, MetricFamily.GPU, "monitor_gpu_");
    }

    /** Writes one GPU's gauges, labelled by device id, name and vendor. */
    public static void write(MetricWriteContext ctx, GpuMetric gpu) {
        MetricWriteContext labeled = ctx.withLabel("gpu", gpu.name()).withLabel("device_id", gpu.deviceId());
        if (gpu.vendor() != null) {
            labeled = labeled.withLabel("vendor", gpu.vendor());
        }
        ExtractedSeries.writeAll(labeled, values(), gpu);
    }
}
