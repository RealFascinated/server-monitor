package cc.fascinated.monitor.metrics.server.series;

import cc.fascinated.monitor.metrics.shared.domain.AlertInfo;
import cc.fascinated.monitor.metrics.shared.domain.AlertOperator;
import cc.fascinated.monitor.metrics.shared.domain.AlertSeverity;
import cc.fascinated.monitor.metrics.shared.domain.AlertUnit;
import cc.fascinated.monitor.metrics.server.model.MetricFamily;
import cc.fascinated.monitor.metrics.server.model.VmGaugeSeries;
import cc.fascinated.monitor.metrics.server.model.VmMetricDescriptor;
import cc.fascinated.monitor.metrics.server.model.VmMetricFamily;
import cc.fascinated.monitor.metrics.vm.write.MetricWriteContext;
import cc.fascinated.monitor.server.ingest.payload.ServerDetails;
import cc.fascinated.monitor.server.ingest.payload.ServerMetrics;
import lombok.Getter;
import lombok.experimental.Accessors;
import org.jetbrains.annotations.Nullable;

import java.util.function.Function;

/** Host-wide CPU, memory, load, uptime and filesystem gauges for one server. */
@Getter
@Accessors(fluent = true)
public enum HostSeries implements VmMetricFamily {
    CPU_USAGE("monitor_host_cpu_usage",
            AlertInfo.of("CPU usage", AlertUnit.PERCENT, AlertOperator.MORE_THAN, 90).asDefault(300, AlertSeverity.WARNING), ServerMetrics::cpuUsage),
    MEM_USAGE("monitor_host_mem_usage", ServerMetrics::memoryUsage),
    MEM_USAGE_PCT("monitor_host_mem_usage_pct",
            AlertInfo.of("Memory usage", AlertUnit.PERCENT, AlertOperator.MORE_THAN, 90).asDefault(300, AlertSeverity.WARNING),
            (ServerMetrics metrics) -> metrics.memoryUsage() != null && metrics.memoryTotal() != null && metrics.memoryTotal() > 0
                    ? (Double) (metrics.memoryUsage() * 100.0 / metrics.memoryTotal()) : null),
    MEM_AVAILABLE("monitor_host_mem_available",
            AlertInfo.of("Available memory", AlertUnit.BYTES, AlertOperator.LESS_THAN, 536870912), ServerMetrics::memoryAvailable),
    MEM_TOTAL("monitor_host_mem_total", ServerMetrics::memoryTotal),
    LOAD_1("monitor_host_load_1",
            AlertInfo.of("Load average (1m)", AlertUnit.COUNT, AlertOperator.MORE_THAN, 4), ServerMetrics::load1),
    LOAD_5("monitor_host_load_5",
            AlertInfo.of("Load average (5m)", AlertUnit.COUNT, AlertOperator.MORE_THAN, 4), ServerMetrics::load5),
    LOAD_15("monitor_host_load_15",
            AlertInfo.of("Load average (15m)", AlertUnit.COUNT, AlertOperator.MORE_THAN, 4), ServerMetrics::load15),
    CPU_USER_PCT("monitor_host_cpu_user_pct", ServerMetrics::cpuUserPercent),
    CPU_SYSTEM_PCT("monitor_host_cpu_system_pct",
            AlertInfo.of("CPU system time", AlertUnit.PERCENT, AlertOperator.MORE_THAN, 50), ServerMetrics::cpuSystemPercent),
    CPU_IOWAIT_PCT("monitor_host_cpu_iowait_pct",
            AlertInfo.of("CPU I/O wait", AlertUnit.PERCENT, AlertOperator.MORE_THAN, 40), ServerMetrics::cpuIowaitPercent),
    CPU_STEAL_PCT("monitor_host_cpu_steal_pct",
            AlertInfo.of("CPU steal", AlertUnit.PERCENT, AlertOperator.MORE_THAN, 20), ServerMetrics::cpuStealPercent),
    MEM_BUFFERS("monitor_host_mem_buffers", ServerMetrics::memoryBuffers),
    MEM_CACHED("monitor_host_mem_cached", ServerMetrics::memoryCached),
    MEM_DIRTY_BYTES("monitor_host_mem_dirty_bytes",
            AlertInfo.of("Dirty memory", AlertUnit.BYTES, AlertOperator.MORE_THAN, 268435456), ServerMetrics::memoryDirtyBytes),
    MEM_WRITEBACK_BYTES("monitor_host_mem_writeback_bytes",
            AlertInfo.of("Memory writeback", AlertUnit.BYTES, AlertOperator.MORE_THAN, 536870912), ServerMetrics::memoryWritebackBytes),
    PAGE_CACHE_HIT_PERCENT("monitor_host_page_cache_hit_percent", ServerMetrics::pageCacheHitPercent),
    SWAP_USED("monitor_host_swap_used",
            AlertInfo.of("Swap used", AlertUnit.BYTES, AlertOperator.MORE_THAN, 1073741824), ServerMetrics::swapUsed),
    SWAP_TOTAL("monitor_host_swap_total", ServerMetrics::swapTotal),
    PROCESS_COUNT("monitor_host_process_count", ServerMetrics::processCount),
    RUNNING_PROCESSES("monitor_host_running_processes", ServerMetrics::runningProcesses),
    CTX_SWITCHES_PER_SECOND("monitor_host_ctx_switches_per_second", ServerMetrics::contextSwitchesPerSecond),
    INTERRUPTS_PER_SECOND("monitor_host_interrupts_per_second", ServerMetrics::interruptsPerSecond),
    FD_OPEN("monitor_host_fd_open", ServerMetrics::fdOpen),
    FD_MAX("monitor_host_fd_max", ServerMetrics::fdMax),
    FD_USAGE_PCT("monitor_host_fd_usage_pct",
            AlertInfo.of("File descriptor usage", AlertUnit.PERCENT, AlertOperator.MORE_THAN, 90), ServerMetrics::fdUsagePercent),
    OOM_KILLS_TOTAL("monitor_host_oom_kills_total", ServerMetrics::oomKillsTotal),
    OOM_KILLS_PER_SECOND("monitor_host_oom_kills_per_second",
            AlertInfo.of("Out-of-memory kills", AlertUnit.COUNT, AlertOperator.MORE_THAN, 0).asDefault(0, AlertSeverity.WARNING), ServerMetrics::oomKillsPerSecond),
    TCP_RETRANS_SEGMENTS_PER_SECOND("monitor_host_tcp_retrans_segments_per_second",
            AlertInfo.of("TCP retransmits", AlertUnit.COUNT, AlertOperator.MORE_THAN, 0), ServerMetrics::tcpRetransSegmentsPerSecond),
    TCP_LISTEN_OVERFLOWS_PER_SECOND("monitor_host_tcp_listen_overflows_per_second",
            AlertInfo.of("TCP listen queue overflows", AlertUnit.COUNT, AlertOperator.MORE_THAN, 0), ServerMetrics::tcpListenOverflowsPerSecond),
    TCP_LISTEN_DROPS_PER_SECOND("monitor_host_tcp_listen_drops_per_second",
            AlertInfo.of("TCP listen queue drops", AlertUnit.COUNT, AlertOperator.MORE_THAN, 0), ServerMetrics::tcpListenDropsPerSecond),
    CONNTRACK_ENTRIES("monitor_host_conntrack_entries", ServerMetrics::conntrackEntries),
    CONNTRACK_MAX("monitor_host_conntrack_max", ServerMetrics::conntrackMax),
    CONNTRACK_USAGE_PERCENT("monitor_host_conntrack_usage_percent",
            AlertInfo.of("Conntrack table usage", AlertUnit.PERCENT, AlertOperator.MORE_THAN, 90), ServerMetrics::conntrackUsagePercent),
    CPU_CLOCK_MHZ("monitor_host_cpu_clock_mhz", null, null, ServerDetails::cpuClockMhz),
    CPU_POWER_WATTS("monitor_host_cpu_power_watts",
            AlertInfo.of("CPU power", AlertUnit.WATTS, AlertOperator.MORE_THAN, 150), ServerMetrics::cpuPowerWatts),
    BATTERY_PCT("monitor_host_battery_pct",
            AlertInfo.of("Battery level", AlertUnit.PERCENT, AlertOperator.LESS_THAN, 20), ServerMetrics::batteryPercent),
    CLOCK_SYNCED("monitor_host_clock_synced",
            AlertInfo.of("Clock synchronisation", AlertUnit.STATE, AlertOperator.LESS_THAN, 1), (ServerMetrics metrics) -> VmGaugeSeries.flag(metrics.clockSynced())),
    CLOCK_ERROR_MS("monitor_host_clock_error_ms",
            AlertInfo.of("Clock error", AlertUnit.MILLISECONDS, AlertOperator.MORE_THAN, 500), ServerMetrics::clockErrorMs),
    CLOCK_OFFSET_MS("monitor_host_clock_offset_ms", ServerMetrics::clockOffsetMs),
    REBOOT_REQUIRED("monitor_host_reboot_required",
            AlertInfo.of("Reboot required", AlertUnit.COUNT, AlertOperator.MORE_THAN, 0), (ServerMetrics metrics) -> VmGaugeSeries.flag(metrics.rebootRequired()));

    private final VmMetricDescriptor descriptor;
    private final Function<ServerMetrics, Number> metricsExtractor;
    @Nullable
    private final Function<ServerDetails, Number> detailsExtractor;

    HostSeries(String metricName, Function<ServerMetrics, Number> metricsExtractor) {
        this(metricName, null, metricsExtractor, null);
    }

    HostSeries(String metricName, @Nullable AlertInfo alertInfo, Function<ServerMetrics, Number> metricsExtractor) {
        this(metricName, alertInfo, metricsExtractor, null);
    }

    /** A series read from the server's details rather than its metrics; pass null for the metrics extractor. */
    HostSeries(String metricName, @Nullable AlertInfo alertInfo, @Nullable Function<ServerMetrics, Number> metricsExtractor,
               @Nullable Function<ServerDetails, Number> detailsExtractor) {
        this.descriptor = new VmMetricDescriptor(metricName, alertInfo, MetricFamily.HOST, "monitor_host_");
        this.metricsExtractor = metricsExtractor;
        this.detailsExtractor = detailsExtractor;
    }

    /** Writes one host sample, skipping the values the agent did not report. */
    public static void write(MetricWriteContext ctx, ServerMetrics metrics, ServerDetails details) {
        for (HostSeries series : values()) {
            Number value = series.detailsExtractor != null
                    ? series.detailsExtractor.apply(details)
                    : series.metricsExtractor.apply(metrics);
            series.writeValue(ctx, value);
        }
    }
}
