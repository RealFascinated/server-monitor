package cc.fascinated.monitor.metrics.server.series;

import cc.fascinated.monitor.metrics.shared.domain.AlertInfo;
import cc.fascinated.monitor.metrics.shared.domain.AlertOperator;
import cc.fascinated.monitor.metrics.shared.domain.AlertSeverity;
import cc.fascinated.monitor.metrics.shared.domain.AlertUnit;
import cc.fascinated.monitor.metrics.server.model.MetricFamily;
import cc.fascinated.monitor.metrics.server.model.VmMetricDescriptor;
import cc.fascinated.monitor.metrics.server.model.VmMetricFamily;
import cc.fascinated.monitor.metrics.vm.write.MetricWriteContext;
import cc.fascinated.monitor.agent.payload.GpuMetric;
import lombok.Getter;
import lombok.experimental.Accessors;
import org.jetbrains.annotations.Nullable;

/** Utilisation, memory, temperature and power for each GPU the host exposes. */
@Getter
@Accessors(fluent = true)
public enum GpuSeries implements VmMetricFamily {
    USAGE_PERCENT("monitor_gpu_usage_percent",
            AlertInfo.of("GPU usage", AlertUnit.PERCENT, AlertOperator.MORE_THAN, 95)),
    ENCODER_USAGE_PERCENT("monitor_gpu_encoder_usage_percent",
            AlertInfo.of("GPU encoder usage", AlertUnit.PERCENT, AlertOperator.MORE_THAN, 95)),
    DECODER_USAGE_PERCENT("monitor_gpu_decoder_usage_percent",
            AlertInfo.of("GPU decoder usage", AlertUnit.PERCENT, AlertOperator.MORE_THAN, 95)),
    MEMORY_USED_BYTES("monitor_gpu_memory_used_bytes"),
    MEMORY_TOTAL_BYTES("monitor_gpu_memory_total_bytes"),
    TEMPERATURE_CELSIUS("monitor_gpu_temperature_celsius",
            AlertInfo.of("GPU temperature", AlertUnit.TEMPERATURE, AlertOperator.MORE_THAN, 85)),
    POWER_WATTS("monitor_gpu_power_watts",
            AlertInfo.of("GPU power", AlertUnit.WATTS, AlertOperator.MORE_THAN, 300));

    private final VmMetricDescriptor descriptor;

    GpuSeries(String metricName) {
        this(metricName, null);
    }

    GpuSeries(String metricName, @Nullable AlertInfo alertInfo) {
        this.descriptor = new VmMetricDescriptor(metricName, alertInfo, MetricFamily.GPU, "monitor_gpu_");
    }

    /** Writes one GPU's gauges, labelled by device id, name and vendor. */
    public static void write(MetricWriteContext ctx, GpuMetric gpu) {
        MetricWriteContext labeled = ctx.withLabel("gpu", gpu.name()).withLabel("device_id", gpu.deviceId());
        if (gpu.vendor() != null) {
            labeled = labeled.withLabel("vendor", gpu.vendor());
        }
        USAGE_PERCENT.write(labeled, gpu.usagePercent());
        ENCODER_USAGE_PERCENT.writeNullable(labeled, gpu.encoderUsagePercent());
        DECODER_USAGE_PERCENT.writeNullable(labeled, gpu.decoderUsagePercent());
        MEMORY_USED_BYTES.writeNullable(labeled, gpu.memoryUsedBytes());
        MEMORY_TOTAL_BYTES.writeNullable(labeled, gpu.memoryTotalBytes());
        TEMPERATURE_CELSIUS.writeNullable(labeled, gpu.temperatureCelsius());
        POWER_WATTS.writeNullable(labeled, gpu.powerWatts());
    }
}
