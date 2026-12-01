import type {
  DiskMetrics,
  GpuMetrics,
  MdArrayMetrics,
  MetricValues,
  NetworkMetrics,
  PsiMetrics,
  ServerMetricsResponse,
  SmartDeviceMetrics,
  TemperatureMetrics,
  TcpConnectionMetrics,
  ZfsPoolMetrics,
} from "@/lib/api/user/metrics"
import {
  BATTERY_THRESHOLDS,
  PERCENT_THRESHOLDS,
  TEMPERATURE_THRESHOLDS,
} from "@/lib/metrics/chart-thresholds"
import type { ChartThreshold } from "@/lib/metrics/chart-thresholds"
import type {
  MetricChartConfig,
  TooltipSortEntry,
} from "@/lib/metrics/chart-config"
import { chartSeries, hasSeriesData } from "@/lib/metrics/series"
import {
  convertedTemperatureFormatter,
  convertTemperatureThresholds,
  convertTemperatureValues,
} from "@/lib/metrics/temperature"
import type { TemperatureUnit } from "@/lib/metrics/temperature"
import {
  formatCount,
  formatDurationSeconds,
  formatMegahertz,
  formatMilliseconds,
  formatMemoryBytes,
  formatNetworkRate,
  formatNumber,
  formatPercentValue,
  formatRate,
  formatWatts,
} from "@/lib/formatter"

const PERCENT_Y_RANGE = { max: 100 } as const

const PERCENT_RIGHT_AXIS = {
  rightYRange: PERCENT_Y_RANGE,
  rightValueFormatter: formatPercentValue,
} as const

function percentSeries(label: string, values: MetricValues) {
  return chartSeries(label, values, { axis: "right" })
}

function loadAverageThresholds(
  coreCount: number
): ChartThreshold[] | undefined {
  if (coreCount < 1) {
    return undefined
  }

  return [
    { value: coreCount, level: "warning" },
    { value: coreCount * 2, level: "critical" },
  ]
}

function cpuCoreIndex(label: string): number {
  const match = /\d+$/.exec(label)
  return match ? Number(match[0]) : 0
}

function compareCpuCoreLabels(
  a: TooltipSortEntry,
  b: TooltipSortEntry
): number {
  return cpuCoreIndex(a.label) - cpuCoreIndex(b.label)
}

function diskCharts(disk: DiskMetrics): MetricChartConfig[] {
  return [
    {
      title: "Usage",
      description: "Filesystem space used as a percentage of total capacity.",
      series: [chartSeries("Usage", disk.usagePercent)],
      valueFormatter: formatPercentValue,
      yRange: PERCENT_Y_RANGE,
      thresholds: PERCENT_THRESHOLDS,
    },
    {
      title: "Capacity",
      description: "Used and total disk space over time.",
      series: [
        chartSeries("Used", disk.usedBytes),
        chartSeries("Total", disk.totalBytes),
      ],
      valueFormatter: formatMemoryBytes,
    },
    {
      title: "ETA until full",
      description:
        "Estimated time until the disk fills, based on the last 24 hours of growth. Hidden while usage is flat or shrinking.",
      series: [chartSeries("ETA", disk.etaUntilFull)],
      valueFormatter: formatDurationSeconds,
    },
    {
      title: "Throughput",
      description: "Disk read and write bytes per second.",
      series: [
        chartSeries("Read", disk.ioReadBps),
        chartSeries("Write", disk.ioWriteBps, { negate: true }),
      ],
      valueFormatter: formatRate,
    },
    {
      title: "I/O usage",
      description: "Disk I/O utilization as a percentage of capacity.",
      series: [chartSeries("Usage", disk.ioUsagePct)],
      valueFormatter: formatPercentValue,
      yRange: PERCENT_Y_RANGE,
      thresholds: PERCENT_THRESHOLDS,
    },
    {
      title: "I/O wait",
      advanced: true,
      description: "Average I/O wait time in milliseconds.",
      series: [chartSeries("Wait", disk.ioWaitMs)],
      valueFormatter: formatMilliseconds,
    },
    {
      title: "Inodes",
      advanced: true,
      description:
        "File metadata slots used vs total. Exhaustion blocks new files even with free space.",
      series: [
        chartSeries("Used", disk.inodeUsed),
        chartSeries("Total", disk.inodeTotal),
      ],
      valueFormatter: formatCount,
    },
    {
      title: "IOPS",
      advanced: true,
      description: "Read and write operations per second.",
      series: [
        chartSeries("Read", disk.readIops),
        chartSeries("Write", disk.writeIops),
      ],
      valueFormatter: formatCount,
    },
    {
      title: "Latency",
      advanced: true,
      description: "Average read and write latency in milliseconds.",
      series: [
        chartSeries("Read", disk.readLatencyMs),
        chartSeries("Write", disk.writeLatencyMs),
      ],
      valueFormatter: formatMilliseconds,
    },
  ]
}

function networkCharts(network: NetworkMetrics): MetricChartConfig[] {
  return [
    {
      title: "Throughput",
      description: "Receive and transmit bandwidth.",
      series: [
        chartSeries("RX", network.rxBps),
        chartSeries("TX", network.txBps, { negate: true }),
      ],
      valueFormatter: formatNetworkRate,
    },
    {
      title: "Packets",
      advanced: true,
      description: "Packets received and transmitted per second.",
      series: [
        chartSeries("RX", network.rxPacketsPerSecond),
        chartSeries("TX", network.txPacketsPerSecond),
      ],
      valueFormatter: formatCount,
    },
    {
      title: "Errors",
      advanced: true,
      description: "Network errors per second on receive and transmit.",
      series: [
        chartSeries("RX", network.rxErrorsPerSecond),
        chartSeries("TX", network.txErrorsPerSecond),
      ],
      valueFormatter: formatCount,
    },
    {
      title: "Drops",
      advanced: true,
      description:
        "Packets dropped per second on receive and transmit. Drops usually mean a full queue, a saturated link, or a host that cannot keep up.",
      series: [
        chartSeries("RX", network.rxDropsPerSecond),
        chartSeries("TX", network.txDropsPerSecond),
      ],
      valueFormatter: formatCount,
    },
  ]
}

/** SMART health arrives as 1 and 0, which reads better on the axis and legend as words. */
function formatHealthStatus(value: number): string {
  if (value >= 1) return "OK"
  if (value <= 0) return "BAD"
  return ""
}

/**
 * A disk only reports the counters its own interface has, so a chart it can never fill is noise.
 * A disk reporting nothing at all keeps them, which is a fresh agent rather than a wrong one.
 */
function smartCharts(
  disk: SmartDeviceMetrics,
  temperatureUnit: TemperatureUnit
): MetricChartConfig[] {
  const charts: MetricChartConfig[] = [
    {
      title: "Health",
      description:
        "The drive's own SMART self-assessment. BAD means it has reported itself as failing or about to fail.",
      series: [chartSeries("Status", disk.healthPassed)],
      valueFormatter: formatHealthStatus,
      yRange: { max: 1 },
    },
    {
      title: "Temperature",
      description: "Drive temperature as reported by the drive itself.",
      series: [
        chartSeries(
          "Temperature",
          convertTemperatureValues(disk.temperatureCelsius, temperatureUnit)
        ),
      ],
      valueFormatter: convertedTemperatureFormatter(temperatureUnit),
      thresholds: convertTemperatureThresholds(
        TEMPERATURE_THRESHOLDS,
        temperatureUnit
      ),
    },
    {
      title: "Wear",
      description:
        "Percentage of the drive's rated endurance used, and the spare capacity still available. NVMe drives report both, many SATA SSDs report endurance used instead, spinning disks report neither. Wear above 100% is possible once the rating is exceeded.",
      series: [
        percentSeries("Used", disk.percentageUsed),
        percentSeries("Spare", disk.availableSpare),
        percentSeries("Endurance", disk.enduranceUsedPercent),
      ],
      valueFormatter: formatPercentValue,
      ...PERCENT_RIGHT_AXIS,
    },
    {
      title: "Estimated life remaining",
      description:
        "Estimated time until the drive reaches its rated endurance, at its average wear rate so far. Rough for drives with little wear.",
      series: [chartSeries("Life remaining", disk.etaUntilWornOut)],
      valueFormatter: formatDurationSeconds,
    },
    {
      title: "Bad sectors",
      description:
        "Sectors the drive has moved out of service, sectors waiting to be moved, and the events that triggered reallocation. A rising count is an early sign of a failing disk.",
      series: [
        chartSeries("Reallocated", disk.reallocatedSectors),
        chartSeries("Reallocated events", disk.reallocatedEvents),
        chartSeries("Pending", disk.pendingSectors),
      ],
      valueFormatter: formatCount,
    },
    {
      title: "Uncorrectable data",
      description:
        "Reads the drive could not recover with its own error correction. The two ATA counts cover SATA disks and media errors cover NVMe; any increase means the drive gave up on data it could not read back.",
      series: [
        chartSeries("Reported uncorrect", disk.reportedUncorrect),
        chartSeries("Offline uncorrectable", disk.offlineUncorrectable),
        chartSeries("Media errors", disk.mediaErrors),
      ],
      valueFormatter: formatCount,
    },
    {
      title: "Interface errors",
      description:
        "CRC errors the drive counted on the SATA link. They point at the cable, port or backplane rather than at the disk itself.",
      series: [chartSeries("UDMA CRC errors", disk.udmaCrcErrors)],
      valueFormatter: formatCount,
    },
    {
      title: "Error log",
      description:
        "Entries the drive has recorded in its ATA error log over its whole life, including the failed commands behind the other counts on this page.",
      series: [chartSeries("Error log entries", disk.errorLogEntries)],
      valueFormatter: formatCount,
    },
    {
      title: "Unsafe shutdowns",
      description:
        "Power-loss events the drive noticed. NVMe counts shutdowns without a clean power-down; ATA counts the emergency head parks they forced.",
      series: [
        chartSeries("Unsafe shutdowns", disk.unsafeShutdowns),
        chartSeries("Power-off retracts", disk.powerOffRetracts),
      ],
      valueFormatter: formatCount,
    },
    {
      title: "Cycle counts",
      description:
        "Mechanical cycles accumulated over the drive's life. Head load cycles carry a rated limit, usually in the hundreds of thousands, and are the one to watch on desktop and surveillance drives.",
      series: [
        chartSeries("Load cycles", disk.loadCycleCount),
        chartSeries("Start-stop", disk.startStopCounts),
        chartSeries("Power cycles", disk.powerCycleCount),
      ],
      valueFormatter: formatCount,
    },
    {
      title: "Helium seal",
      description:
        "Helium pressure inside a sealed drive. Anything below 100% means the seal has leaked. Only helium-filled drives report it.",
      series: [percentSeries("Seal", disk.heliumPercent)],
      valueFormatter: formatPercentValue,
      ...PERCENT_RIGHT_AXIS,
    },
    {
      title: "Power-on hours",
      description: "Hours the drive has spent powered on over its whole life.",
      series: [chartSeries("Power-on hours", disk.powerOnHours)],
      valueFormatter: formatCount,
      seriesFormatters: [(hours) => formatDurationSeconds(hours * 3_600)],
    },
    {
      title: "Usage",
      description:
        "Total data written to and read from the drive over its life. NVMe drives report both from their health log; on SATA drives they come from vendor attributes, which many desktop and surveillance drives omit.",
      series: [
        chartSeries("Written", disk.dataWrittenBytes),
        chartSeries("Read", disk.dataReadBytes),
      ],
      valueFormatter: formatMemoryBytes,
    },
  ]
  const filled = charts.filter((chart) => hasSeriesData(chart.series))
  return filled.length > 0 ? filled : charts
}

function gpuCharts(
  gpu: GpuMetrics,
  temperatureUnit: TemperatureUnit
): MetricChartConfig[] {
  return [
    {
      title: "Utilization",
      description: "Overall GPU core busy percentage.",
      series: [chartSeries("Usage", gpu.usagePercent)],
      valueFormatter: formatPercentValue,
      yRange: PERCENT_Y_RANGE,
      thresholds: PERCENT_THRESHOLDS,
    },
    {
      title: "Encode/decode",
      description:
        "Video encoder and decoder utilization on supported GPUs (for example NVENC/NVDEC on NVIDIA).",
      series: [
        chartSeries("Encoder", gpu.encoderUsagePercent),
        chartSeries("Decoder", gpu.decoderUsagePercent),
      ],
      valueFormatter: formatPercentValue,
      yRange: PERCENT_Y_RANGE,
      thresholds: PERCENT_THRESHOLDS,
    },
    {
      title: "Memory",
      description: "GPU memory used vs total.",
      series: [
        chartSeries("Used", gpu.memoryUsedBytes),
        chartSeries("Total", gpu.memoryTotalBytes),
      ],
      valueFormatter: formatMemoryBytes,
    },
    {
      title: "Temperature",
      description: "GPU die temperature.",
      series: [
        chartSeries(
          "Temperature",
          convertTemperatureValues(gpu.temperatureCelsius, temperatureUnit)
        ),
      ],
      valueFormatter: convertedTemperatureFormatter(temperatureUnit),
      thresholds: convertTemperatureThresholds(
        TEMPERATURE_THRESHOLDS,
        temperatureUnit
      ),
    },
    {
      title: "Power",
      description: "GPU power draw in watts.",
      series: [chartSeries("Watts", gpu.powerWatts)],
      valueFormatter: formatWatts,
    },
  ]
}

function containerCharts(
  containers: ServerMetricsResponse["containers"]
): MetricChartConfig[] {
  const items = containers ?? []

  return [
    {
      title: "CPU",
      description:
        "Per-container CPU share stacked. Hover the chart for values at a point in time.",
      mode: "stack",
      series: items.map((container) =>
        chartSeries(container.container, container.cpuUsage)
      ),
      valueFormatter: formatPercentValue,
      yRange: PERCENT_Y_RANGE,
      thresholds: PERCENT_THRESHOLDS,
      showCurrentValues: false,
    },
    {
      title: "Memory",
      description:
        "Per-container memory usage stacked. Hover the chart for values at a point in time.",
      mode: "stack",
      series: items.map((container) =>
        chartSeries(container.container, container.memoryUsage)
      ),
      valueFormatter: formatMemoryBytes,
      showCurrentValues: false,
    },
    {
      title: "Network received",
      description:
        "Per-container inbound traffic stacked. Containers on host networking are not listed, and the agent needs access to the host's processes (pid: host when containerised).",
      mode: "stack",
      series: items.map((container) =>
        chartSeries(container.container, container.networkRxBytesPerSecond)
      ),
      valueFormatter: formatNetworkRate,
      showCurrentValues: false,
    },
    {
      title: "Network sent",
      description: "Per-container outbound traffic stacked.",
      mode: "stack",
      series: items.map((container) =>
        chartSeries(container.container, container.networkTxBytesPerSecond)
      ),
      valueFormatter: formatNetworkRate,
      showCurrentValues: false,
    },
    {
      title: "Disk read",
      description: "Per-container block device reads stacked.",
      mode: "stack",
      series: items.map((container) =>
        chartSeries(container.container, container.blockReadBytesPerSecond)
      ),
      valueFormatter: formatRate,
      showCurrentValues: false,
    },
    {
      title: "Disk write",
      description: "Per-container block device writes stacked.",
      mode: "stack",
      series: items.map((container) =>
        chartSeries(container.container, container.blockWriteBytesPerSecond)
      ),
      valueFormatter: formatRate,
      showCurrentValues: false,
    },
  ]
}

function zfsPoolCharts(pool: ZfsPoolMetrics): MetricChartConfig[] {
  return [
    {
      title: "Capacity",
      description:
        "Pool capacity, fragmentation, and scrub/resilver scan progress.",
      series: [
        chartSeries("Capacity", pool.capacityPercent),
        chartSeries("Fragmentation", pool.fragmentationPercent),
        chartSeries("Scan", pool.scanPercent),
      ],
      valueFormatter: formatPercentValue,
      yRange: PERCENT_Y_RANGE,
      thresholds: PERCENT_THRESHOLDS,
    },
    {
      title: "Space",
      description: "Allocated, free, and total pool space.",
      series: [
        chartSeries("Allocated", pool.allocatedBytes),
        chartSeries("Free", pool.freeBytes),
        chartSeries("Total", pool.totalBytes),
      ],
      valueFormatter: formatMemoryBytes,
    },
    {
      title: "I/O",
      description: "Pool read and write throughput.",
      series: [
        chartSeries("Read", pool.readBps),
        chartSeries("Write", pool.writeBps),
      ],
      valueFormatter: formatRate,
    },
    {
      title: "IOPS",
      description: "Pool read and write operations per second.",
      series: [
        chartSeries("Read", pool.readIops),
        chartSeries("Write", pool.writeIops),
      ],
      valueFormatter: formatCount,
    },
    {
      title: "Checksum errors",
      description: "ZFS checksum errors detected on this pool.",
      series: [chartSeries("Errors", pool.checksumErrors)],
      valueFormatter: formatCount,
    },
  ]
}

function mdArrayCharts(array: MdArrayMetrics): MetricChartConfig[] {
  return [
    {
      title: "Disks",
      description: "Active disks compared to the array's total disk count.",
      series: [
        chartSeries("Active", array.disksActive),
        chartSeries("Total", array.disksTotal),
      ],
      valueFormatter: formatCount,
    },
    {
      title: "Array state",
      description:
        "Degraded state (1 = degraded) and the number of failed disks.",
      series: [
        chartSeries("Degraded", array.degraded),
        chartSeries("Failed", array.disksFailed),
      ],
      valueFormatter: formatCount,
    },
    {
      title: "Sync progress",
      description:
        "Progress and speed of a resync, recovery, check, or reshape.",
      series: [
        chartSeries("Progress", array.syncPercent),
        chartSeries("Speed", array.syncSpeedKbps, { axis: "right" }),
      ],
      valueFormatter: formatPercentValue,
      seriesFormatters: [
        formatPercentValue,
        (value) => `${formatCount(value)} KB/s`,
      ],
      rightValueFormatter: (value) => `${formatCount(value)} KB/s`,
    },
  ]
}

function hostCpuCharts(
  host: NonNullable<ServerMetricsResponse["host"]>,
  cpuCores: ServerMetricsResponse["cpuCores"]
): MetricChartConfig[] {
  return [
    {
      title: "CPU breakdown",
      description:
        "User, system, I/O wait, and steal time stacked as a share of CPU capacity. I/O wait is time spent waiting on disk. Steal is time taken by the hypervisor on VMs.",
      mode: "stack",
      series: [
        chartSeries("User", host.cpuUserPct),
        chartSeries("System", host.cpuSystemPct),
        chartSeries("IO wait", host.cpuIowaitPct),
        chartSeries("Steal", host.cpuStealPct),
      ],
      valueFormatter: formatPercentValue,
      yRange: PERCENT_Y_RANGE,
      thresholds: PERCENT_THRESHOLDS,
    },
    {
      title: "Load average",
      advanced: true,
      description:
        "Runnable and blocked tasks averaged over 1, 5, and 15 minutes. Compare to logical CPU count. Sustained load near or above core count indicates saturation.",
      series: [
        chartSeries("1 min", host.load1),
        chartSeries("5 min", host.load5),
        chartSeries("15 min", host.load15),
      ],
      valueFormatter: formatNumber,
      thresholds: loadAverageThresholds(cpuCores?.length ?? 0),
    },
    {
      title: "Per-core usage",
      advanced: true,
      description: "Utilization per logical CPU core.",
      series: (cpuCores ?? []).map((core) =>
        chartSeries(core.cpu, core.cpuCorePct)
      ),
      valueFormatter: formatPercentValue,
      yRange: PERCENT_Y_RANGE,
      thresholds: PERCENT_THRESHOLDS,
      showCurrentValues: false,
      tooltipColumnSize: 16,
      tooltipSort: compareCpuCoreLabels,
    },
    {
      title: "CPU clock",
      advanced: true,
      description: "Current CPU frequency.",
      series: [chartSeries("MHz", host.cpuClockMhz)],
      valueFormatter: formatMegahertz,
    },
    {
      title: "CPU power",
      advanced: true,
      description: "Processor power draw in watts.",
      series: [chartSeries("Watts", host.cpuPowerWatts)],
      valueFormatter: formatWatts,
    },
  ]
}

function hostMemoryCharts(
  host: NonNullable<ServerMetricsResponse["host"]>
): MetricChartConfig[] {
  return [
    {
      title: "Physical memory",
      description: "Used, available, and total RAM.",
      series: [
        chartSeries("Used", host.memUsage),
        chartSeries("Available", host.memAvailable),
        chartSeries("Total", host.memTotal),
      ],
      valueFormatter: formatMemoryBytes,
    },
    {
      title: "Buffers & cache",
      description: "Kernel buffers and page cache.",
      series: [
        chartSeries("Buffers", host.memBuffers),
        chartSeries("Cached", host.memCached),
      ],
      valueFormatter: formatMemoryBytes,
    },
    {
      title: "Page cache hit rate",
      advanced: true,
      description:
        "Share of page cache lookups served without reading from disk. Low rates mean the working set no longer fits in memory.",
      series: [chartSeries("Hit rate", host.pageCacheHitPercent)],
      valueFormatter: formatPercentValue,
      yRange: PERCENT_Y_RANGE,
    },
    {
      title: "Dirty & writeback",
      advanced: true,
      description:
        "Pages waiting to be written to disk, and pages currently under writeback.",
      series: [
        chartSeries("Dirty", host.memDirtyBytes),
        chartSeries("Writeback", host.memWritebackBytes),
      ],
      valueFormatter: formatMemoryBytes,
    },
    {
      title: "Swap",
      description: "Swap space used vs total.",
      series: [
        chartSeries("Used", host.swapUsed),
        chartSeries("Total", host.swapTotal),
      ],
      valueFormatter: formatMemoryBytes,
    },
    {
      title: "OOM kills",
      description:
        "Out-of-memory killer events. Total is cumulative; rate is kills per second.",
      series: [
        chartSeries("Total", host.oomKillsTotal),
        chartSeries("Kills/s", host.oomKillsPerSecond),
      ],
      valueFormatter: formatCount,
      seriesFormatters: [formatCount, (value) => `${formatCount(value)}/s`],
    },
  ]
}

function stallSeries(
  some10: MetricValues,
  some60: MetricValues,
  some300: MetricValues,
  full10: MetricValues,
  full60: MetricValues,
  full300: MetricValues
) {
  return [
    chartSeries("Some 10s", some10),
    chartSeries("Some 1 min", some60),
    chartSeries("Some 5 min", some300),
    chartSeries("Full 10s", full10),
    chartSeries("Full 1 min", full60),
    chartSeries("Full 5 min", full300),
  ]
}

function psiCharts(psi: PsiMetrics | null | undefined): MetricChartConfig[] {
  if (!psi) {
    return []
  }

  return [
    {
      title: "CPU stall",
      description:
        "Share of time tasks were stalled waiting for CPU time. Some counts periods when at least one task was waiting, full when every non-idle task was. Unlike load average, time spent running does not count.",
      series: stallSeries(
        psi.cpuSomeAvg10Pct,
        psi.cpuSomeAvg60Pct,
        psi.cpuSomeAvg300Pct,
        psi.cpuFullAvg10Pct,
        psi.cpuFullAvg60Pct,
        psi.cpuFullAvg300Pct
      ),
      valueFormatter: formatPercentValue,
      showCurrentValues: false,
    },
    {
      title: "Memory stall",
      description:
        "Share of time tasks were stalled on memory, waiting for pages to be reclaimed or read back from swap. Sustained full pressure means the host is thrashing.",
      series: stallSeries(
        psi.memorySomeAvg10Pct,
        psi.memorySomeAvg60Pct,
        psi.memorySomeAvg300Pct,
        psi.memoryFullAvg10Pct,
        psi.memoryFullAvg60Pct,
        psi.memoryFullAvg300Pct
      ),
      valueFormatter: formatPercentValue,
      showCurrentValues: false,
    },
    {
      title: "I/O stall",
      description:
        "Share of time tasks were stalled waiting for disk I/O. Full pressure is the stronger signal: nothing else could make progress while it lasted.",
      series: stallSeries(
        psi.ioSomeAvg10Pct,
        psi.ioSomeAvg60Pct,
        psi.ioSomeAvg300Pct,
        psi.ioFullAvg10Pct,
        psi.ioFullAvg60Pct,
        psi.ioFullAvg300Pct
      ),
      valueFormatter: formatPercentValue,
      showCurrentValues: false,
    },
  ]
}

function hostSystemCharts(
  host: NonNullable<ServerMetricsResponse["host"]>
): MetricChartConfig[] {
  return [
    {
      title: "Processes",
      description: "Total and currently running processes.",
      series: [
        chartSeries("Total", host.processCount),
        chartSeries("Running", host.runningProcesses),
      ],
      valueFormatter: formatCount,
    },
    {
      title: "Scheduling",
      description: "Context switches and hardware interrupts per second.",
      series: [
        chartSeries("Context switches/s", host.ctxSwitchesPerSecond),
        chartSeries("Interrupts/s", host.interruptsPerSecond),
      ],
      valueFormatter: formatCount,
    },
    {
      title: "File descriptors",
      description:
        "Open file descriptors vs the kernel limit. High usage can block new connections and file opens.",
      series: [
        chartSeries("Open", host.fdOpen),
        chartSeries("Max", host.fdMax),
        percentSeries("Usage", host.fdUsagePct),
      ],
      valueFormatter: formatCount,
      seriesFormatters: [formatCount, formatCount, formatPercentValue],
      ...PERCENT_RIGHT_AXIS,
    },
    {
      title: "Clock accuracy",
      description:
        "How far this host's clock is from its time source (positive means ahead), and the kernel's own estimate of its error. Offset is only reported where the time daemon exposes it (chrony, Windows Time).",
      series: [
        chartSeries("Offset", host.clockOffsetMs),
        chartSeries("Error estimate", host.clockErrorMs),
      ],
      valueFormatter: formatMilliseconds,
    },
    {
      title: "Clock synchronised",
      description:
        "1 while the host reports its clock as synchronised to a time source, 0 while it is not. A drifting clock quietly breaks TLS, logs and scheduled jobs.",
      series: [chartSeries("Synced", host.clockSynced)],
      valueFormatter: formatCount,
    },
  ]
}

function hostTcpQualityCharts(
  host: NonNullable<ServerMetricsResponse["host"]>
): MetricChartConfig[] {
  return [
    {
      title: "Retransmits",
      description:
        "TCP segments retransmitted per second. Sustained retransmits mean packets are being lost somewhere on the path, so throughput drops while the link still looks busy.",
      series: [chartSeries("Retransmits/s", host.tcpRetransSegmentsPerSecond)],
      valueFormatter: formatCount,
      seriesFormatters: [(value) => `${formatCount(value)}/s`],
    },
    {
      title: "Listen queue",
      description:
        "New connections that overflowed or were dropped from a listening socket queue per second. Anything above zero means the host accepted more connections than the application could take.",
      series: [
        chartSeries("Overflows/s", host.tcpListenOverflowsPerSecond),
        chartSeries("Drops/s", host.tcpListenDropsPerSecond),
      ],
      valueFormatter: formatCount,
      seriesFormatters: [(value) => `${formatCount(value)}/s`],
    },
  ]
}

function hostConntrackCharts(
  host: NonNullable<ServerMetricsResponse["host"]>
): MetricChartConfig[] {
  return [
    {
      title: "Conntrack table",
      description:
        "Entries in the kernel connection tracking table vs its maximum. A full table drops new connections, so usage near the limit is what to watch.",
      series: [
        chartSeries("Entries", host.conntrackEntries),
        chartSeries("Max", host.conntrackMax),
        percentSeries("Usage", host.conntrackUsagePercent),
      ],
      valueFormatter: formatCount,
      seriesFormatters: [formatCount, formatCount, formatPercentValue],
      ...PERCENT_RIGHT_AXIS,
    },
  ]
}

function hostHardwareCharts(
  host: NonNullable<ServerMetricsResponse["host"]>,
  temperatures: TemperatureMetrics[] | null | undefined,
  temperatureUnit: TemperatureUnit
): MetricChartConfig[] {
  return [
    {
      title: "Temperature",
      description: "Hardware temperature readings from system sensors.",
      series: (temperatures ?? []).map((sensor) =>
        chartSeries(
          sensor.sensor,
          convertTemperatureValues(sensor.temperatureCelsius, temperatureUnit)
        )
      ),
      valueFormatter: convertedTemperatureFormatter(temperatureUnit),
      thresholds: convertTemperatureThresholds(
        TEMPERATURE_THRESHOLDS,
        temperatureUnit
      ),
      showCurrentValues: false,
    },
    {
      title: "Battery",
      description: "Battery charge level on laptops and portable devices.",
      series: [chartSeries("Charge", host.batteryPct)],
      valueFormatter: formatPercentValue,
      yRange: PERCENT_Y_RANGE,
      thresholds: BATTERY_THRESHOLDS,
    },
  ]
}

function tcpCharts(
  tcpConnections: TcpConnectionMetrics[] | null | undefined
): MetricChartConfig[] {
  return [
    {
      title: "Connections by state",
      description:
        "TCP connections grouped by state (for example ESTABLISHED, TIME_WAIT).",
      series: (tcpConnections ?? []).map((tcp) =>
        chartSeries(tcp.state, tcp.connections)
      ),
      valueFormatter: formatCount,
      showCurrentValues: false,
    },
  ]
}

export {
  containerCharts,
  diskCharts,
  gpuCharts,
  hostCpuCharts,
  hostHardwareCharts,
  hostMemoryCharts,
  hostSystemCharts,
  hostTcpQualityCharts,
  hostConntrackCharts,
  mdArrayCharts,
  networkCharts,
  psiCharts,
  smartCharts,
  tcpCharts,
  zfsPoolCharts,
}
