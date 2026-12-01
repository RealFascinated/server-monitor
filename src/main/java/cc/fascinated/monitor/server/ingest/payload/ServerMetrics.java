package cc.fascinated.monitor.server.ingest.payload;

import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Host-wide CPU, memory, load, filesystem and process metrics from one agent sample. */
public record ServerMetrics(
        Double cpuUsage,
        Double memoryUsage,
        Double memoryAvailable,
        Double memoryTotal,
        Double load1,
        Double load5,
        Double load15,
        Double cpuUserPercent,
        Double cpuSystemPercent,
        Double cpuIowaitPercent,
        Double cpuStealPercent,
        Long memoryBuffers,
        Long memoryCached,
        Long memoryDirtyBytes,
        Long memoryWritebackBytes,
        @Nullable Double pageCacheHitPercent,
        Long swapUsed,
        Long swapTotal,
        Long processCount,
        Long runningProcesses,
        Long contextSwitchesPerSecond,
        Long interruptsPerSecond,
        Long fdOpen,
        Long fdMax,
        Double fdUsagePercent,
        Double batteryPercent,
        Long oomKillsTotal,
        Long oomKillsPerSecond,
        @Nullable Double tcpRetransSegmentsPerSecond,
        @Nullable Double tcpListenOverflowsPerSecond,
        @Nullable Double tcpListenDropsPerSecond,
        @Nullable Long conntrackEntries,
        @Nullable Long conntrackMax,
        @Nullable Double conntrackUsagePercent,
        @Nullable Boolean rebootRequired,
        Double cpuPowerWatts,
        @Nullable Boolean clockSynced,
        @Nullable Double clockErrorMs,
        @Nullable Double clockOffsetMs,
        @Nullable List<CpuCoreMetric> cpuCoreMetrics,
        @Nullable List<TemperatureMetric> temperatureMetrics
) {}
