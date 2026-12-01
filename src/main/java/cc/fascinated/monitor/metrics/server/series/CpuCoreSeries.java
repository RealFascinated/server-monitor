package cc.fascinated.monitor.metrics.server.series;

import cc.fascinated.monitor.metrics.shared.domain.AlertInfo;
import cc.fascinated.monitor.metrics.shared.domain.AlertOperator;
import cc.fascinated.monitor.metrics.shared.domain.AlertUnit;
import cc.fascinated.monitor.metrics.server.model.MetricFamily;
import cc.fascinated.monitor.metrics.server.model.VmMetricDescriptor;
import cc.fascinated.monitor.metrics.server.model.VmMetricFamily;
import cc.fascinated.monitor.metrics.vm.write.MetricWriteContext;
import cc.fascinated.monitor.agent.payload.CpuCoreMetric;
import lombok.Getter;
import lombok.experimental.Accessors;
import org.jetbrains.annotations.Nullable;

/** Per-core CPU usage reported by the host, one series per core id. */
@Getter
@Accessors(fluent = true)
public enum CpuCoreSeries implements VmMetricFamily {
    USAGE_PERCENT("monitor_host_cpu_core_pct",
            AlertInfo.of("CPU core usage", AlertUnit.PERCENT, AlertOperator.MORE_THAN, 95));

    private final VmMetricDescriptor descriptor;

    CpuCoreSeries(String metricName) {
        this(metricName, null);
    }

    CpuCoreSeries(String metricName, @Nullable AlertInfo alertInfo) {
        this.descriptor = new VmMetricDescriptor(metricName, alertInfo, MetricFamily.CPU_CORE, "monitor_host_");
    }

    /** Writes one core's usage percentage under its cpu label. */
    public static void write(MetricWriteContext ctx, CpuCoreMetric core) {
        MetricWriteContext labeled = ctx.withLabel("cpu", core.cpu());
        USAGE_PERCENT.write(labeled, core.usagePercent());
    }
}
