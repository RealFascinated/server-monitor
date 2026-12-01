package cc.fascinated.monitor.metrics.server.series;

import cc.fascinated.monitor.metrics.shared.domain.AlertInfo;
import cc.fascinated.monitor.metrics.shared.domain.AlertOperator;
import cc.fascinated.monitor.metrics.shared.domain.AlertUnit;
import cc.fascinated.monitor.metrics.server.model.ExtractedSeries;
import cc.fascinated.monitor.metrics.server.model.MetricFamily;
import cc.fascinated.monitor.metrics.server.model.VmMetricDescriptor;
import cc.fascinated.monitor.metrics.server.model.VmMetricFamily;
import cc.fascinated.monitor.metrics.vm.write.MetricWriteContext;
import cc.fascinated.monitor.server.ingest.payload.PsiMetrics;
import lombok.Getter;
import lombok.experimental.Accessors;
import org.jetbrains.annotations.Nullable;

import java.util.function.Function;

/**
 * Linux Pressure Stall Information: how much of the time tasks were stalled waiting on CPU,
 * memory or I/O. Only the 5-minute averages are alertable; they are the kernel's least noisy
 * window, and a rule that needs to react faster gets its own duration window.
 */
@Getter
@Accessors(fluent = true)
public enum PsiSeries implements VmMetricFamily, ExtractedSeries<PsiMetrics> {
    CPU_SOME_AVG10_PCT("monitor_psi_cpu_some_avg10_pct", PsiMetrics::cpuSomeAvg10Pct),
    CPU_SOME_AVG60_PCT("monitor_psi_cpu_some_avg60_pct", PsiMetrics::cpuSomeAvg60Pct),
    CPU_SOME_AVG300_PCT("monitor_psi_cpu_some_avg300_pct",
            AlertInfo.of("CPU stall pressure", AlertUnit.PERCENT, AlertOperator.MORE_THAN, 50), PsiMetrics::cpuSomeAvg300Pct),
    CPU_SOME_TOTAL_MS("monitor_psi_cpu_some_total_ms", PsiMetrics::cpuSomeTotalMs),
    CPU_FULL_AVG10_PCT("monitor_psi_cpu_full_avg10_pct", PsiMetrics::cpuFullAvg10Pct),
    CPU_FULL_AVG60_PCT("monitor_psi_cpu_full_avg60_pct", PsiMetrics::cpuFullAvg60Pct),
    CPU_FULL_AVG300_PCT("monitor_psi_cpu_full_avg300_pct",
            AlertInfo.of("CPU full stall pressure", AlertUnit.PERCENT, AlertOperator.MORE_THAN, 10), PsiMetrics::cpuFullAvg300Pct),
    CPU_FULL_TOTAL_MS("monitor_psi_cpu_full_total_ms", PsiMetrics::cpuFullTotalMs),
    MEMORY_SOME_AVG10_PCT("monitor_psi_memory_some_avg10_pct", PsiMetrics::memorySomeAvg10Pct),
    MEMORY_SOME_AVG60_PCT("monitor_psi_memory_some_avg60_pct", PsiMetrics::memorySomeAvg60Pct),
    MEMORY_SOME_AVG300_PCT("monitor_psi_memory_some_avg300_pct",
            AlertInfo.of("Memory stall pressure", AlertUnit.PERCENT, AlertOperator.MORE_THAN, 25), PsiMetrics::memorySomeAvg300Pct),
    MEMORY_SOME_TOTAL_MS("monitor_psi_memory_some_total_ms", PsiMetrics::memorySomeTotalMs),
    MEMORY_FULL_AVG10_PCT("monitor_psi_memory_full_avg10_pct", PsiMetrics::memoryFullAvg10Pct),
    MEMORY_FULL_AVG60_PCT("monitor_psi_memory_full_avg60_pct", PsiMetrics::memoryFullAvg60Pct),
    MEMORY_FULL_AVG300_PCT("monitor_psi_memory_full_avg300_pct",
            AlertInfo.of("Memory full stall pressure", AlertUnit.PERCENT, AlertOperator.MORE_THAN, 10), PsiMetrics::memoryFullAvg300Pct),
    MEMORY_FULL_TOTAL_MS("monitor_psi_memory_full_total_ms", PsiMetrics::memoryFullTotalMs),
    IO_SOME_AVG10_PCT("monitor_psi_io_some_avg10_pct", PsiMetrics::ioSomeAvg10Pct),
    IO_SOME_AVG60_PCT("monitor_psi_io_some_avg60_pct", PsiMetrics::ioSomeAvg60Pct),
    IO_SOME_AVG300_PCT("monitor_psi_io_some_avg300_pct",
            AlertInfo.of("I/O stall pressure", AlertUnit.PERCENT, AlertOperator.MORE_THAN, 50), PsiMetrics::ioSomeAvg300Pct),
    IO_SOME_TOTAL_MS("monitor_psi_io_some_total_ms", PsiMetrics::ioSomeTotalMs),
    IO_FULL_AVG10_PCT("monitor_psi_io_full_avg10_pct", PsiMetrics::ioFullAvg10Pct),
    IO_FULL_AVG60_PCT("monitor_psi_io_full_avg60_pct", PsiMetrics::ioFullAvg60Pct),
    IO_FULL_AVG300_PCT("monitor_psi_io_full_avg300_pct",
            AlertInfo.of("I/O full stall pressure", AlertUnit.PERCENT, AlertOperator.MORE_THAN, 25), PsiMetrics::ioFullAvg300Pct),
    IO_FULL_TOTAL_MS("monitor_psi_io_full_total_ms", PsiMetrics::ioFullTotalMs);

    private final VmMetricDescriptor descriptor;
    private final Function<PsiMetrics, Number> extractor;

    PsiSeries(String metricName, Function<PsiMetrics, Number> extractor) {
        this(metricName, null, extractor);
    }

    PsiSeries(String metricName, @Nullable AlertInfo alertInfo, Function<PsiMetrics, Number> extractor) {
        this.extractor = extractor;
        this.descriptor = new VmMetricDescriptor(metricName, alertInfo, MetricFamily.PSI, "monitor_psi_");
    }

    /** Writes one pressure-stall sample for both the some and full variants. */
    public static void write(MetricWriteContext ctx, PsiMetrics psi) {
        ExtractedSeries.writeAll(ctx, values(), psi);
    }
}