import { apiFetch } from "@/lib/auth/api"
import { metricTimeWindowToEpochWindow } from "@/lib/metrics/time-window"
import type { MetricTimeWindow } from "@/lib/metrics/time-window"

export type { MetricTimeRange } from "@/lib/metrics/range"

/** Value array aligned to the response-level `timestamps` array. */
export type MetricValues = (number | null)[] | null | undefined

export type HostMetrics = {
  cpuUsage?: MetricValues
  memUsage?: MetricValues
  memAvailable?: MetricValues
  memTotal?: MetricValues
  load1?: MetricValues
  load5?: MetricValues
  load15?: MetricValues
  cpuUserPct?: MetricValues
  cpuSystemPct?: MetricValues
  cpuIowaitPct?: MetricValues
  cpuStealPct?: MetricValues
  memBuffers?: MetricValues
  memCached?: MetricValues
  memDirtyBytes?: MetricValues
  memWritebackBytes?: MetricValues
  pageCacheHitPercent?: MetricValues
  swapUsed?: MetricValues
  swapTotal?: MetricValues
  processCount?: MetricValues
  runningProcesses?: MetricValues
  ctxSwitchesPerSecond?: MetricValues
  interruptsPerSecond?: MetricValues
  fdOpen?: MetricValues
  fdMax?: MetricValues
  fdUsagePct?: MetricValues
  oomKillsTotal?: MetricValues
  oomKillsPerSecond?: MetricValues
  tcpRetransSegmentsPerSecond?: MetricValues
  tcpListenOverflowsPerSecond?: MetricValues
  tcpListenDropsPerSecond?: MetricValues
  conntrackEntries?: MetricValues
  conntrackMax?: MetricValues
  conntrackUsagePercent?: MetricValues
  rebootRequired?: MetricValues
  cpuClockMhz?: MetricValues
  cpuPowerWatts?: MetricValues
  batteryPct?: MetricValues
  clockSynced?: MetricValues
  clockErrorMs?: MetricValues
  clockOffsetMs?: MetricValues
}

/**
 * Linux Pressure Stall Information. Avg* are the share of time tasks were stalled on a resource
 * over 10 seconds, 1 minute and 5 minutes; "some" means at least one task was stalled, "full"
 * means every non-idle task was. TotalMs is cumulative stall time since boot. Absent when PSI is
 * unavailable (no CONFIG_PSI, or PSI disabled on the kernel command line); the Full fields are
 * absent for CPU on kernels that export only a some line for it.
 */
export type PsiMetrics = {
  cpuSomeAvg10Pct?: MetricValues
  cpuSomeAvg60Pct?: MetricValues
  cpuSomeAvg300Pct?: MetricValues
  cpuSomeTotalMs?: MetricValues
  cpuFullAvg10Pct?: MetricValues
  cpuFullAvg60Pct?: MetricValues
  cpuFullAvg300Pct?: MetricValues
  cpuFullTotalMs?: MetricValues
  memorySomeAvg10Pct?: MetricValues
  memorySomeAvg60Pct?: MetricValues
  memorySomeAvg300Pct?: MetricValues
  memorySomeTotalMs?: MetricValues
  memoryFullAvg10Pct?: MetricValues
  memoryFullAvg60Pct?: MetricValues
  memoryFullAvg300Pct?: MetricValues
  memoryFullTotalMs?: MetricValues
  ioSomeAvg10Pct?: MetricValues
  ioSomeAvg60Pct?: MetricValues
  ioSomeAvg300Pct?: MetricValues
  ioSomeTotalMs?: MetricValues
  ioFullAvg10Pct?: MetricValues
  ioFullAvg60Pct?: MetricValues
  ioFullAvg300Pct?: MetricValues
  ioFullTotalMs?: MetricValues
}

export type CpuCoreMetrics = {
  cpu: string
  cpuCorePct?: MetricValues
}

export type DiskMetrics = {
  disk: string
  usagePercent?: MetricValues
  usedBytes?: MetricValues
  totalBytes?: MetricValues
  ioReadBps?: MetricValues
  ioWriteBps?: MetricValues
  ioUsagePct?: MetricValues
  ioWaitMs?: MetricValues
  inodeUsed?: MetricValues
  inodeTotal?: MetricValues
  readIops?: MetricValues
  writeIops?: MetricValues
  readLatencyMs?: MetricValues
  writeLatencyMs?: MetricValues
  etaUntilFull?: MetricValues
}

export type NetworkMetrics = {
  interface: string
  rxBps?: MetricValues
  txBps?: MetricValues
  rxPacketsPerSecond?: MetricValues
  txPacketsPerSecond?: MetricValues
  rxErrorsPerSecond?: MetricValues
  txErrorsPerSecond?: MetricValues
  rxDropsPerSecond?: MetricValues
  txDropsPerSecond?: MetricValues
}

export type GpuMetrics = {
  gpu: string
  deviceId: string
  vendor: string
  usagePercent?: MetricValues
  encoderUsagePercent?: MetricValues
  decoderUsagePercent?: MetricValues
  memoryUsedBytes?: MetricValues
  memoryTotalBytes?: MetricValues
  temperatureCelsius?: MetricValues
  powerWatts?: MetricValues
}

export type SmartDeviceMetrics = {
  device: string
  model: string
  healthPassed?: MetricValues
  temperatureCelsius?: MetricValues
  powerOnHours?: MetricValues
  powerCycleCount?: MetricValues
  reallocatedSectors?: MetricValues
  reallocatedEvents?: MetricValues
  pendingSectors?: MetricValues
  reportedUncorrect?: MetricValues
  offlineUncorrectable?: MetricValues
  udmaCrcErrors?: MetricValues
  loadCycleCount?: MetricValues
  startStopCounts?: MetricValues
  powerOffRetracts?: MetricValues
  heliumPercent?: MetricValues
  errorLogEntries?: MetricValues
  enduranceUsedPercent?: MetricValues
  percentageUsed?: MetricValues
  etaUntilWornOut?: MetricValues
  availableSpare?: MetricValues
  mediaErrors?: MetricValues
  unsafeShutdowns?: MetricValues
  dataWrittenBytes?: MetricValues
  dataReadBytes?: MetricValues
}

export type ContainerMetrics = {
  container: string
  cpuUsage?: MetricValues
  memoryUsage?: MetricValues
  networkRxBytesPerSecond?: MetricValues
  networkTxBytesPerSecond?: MetricValues
  blockReadBytesPerSecond?: MetricValues
  blockWriteBytesPerSecond?: MetricValues
}

export type TemperatureMetrics = {
  sensor: string
  temperatureCelsius?: MetricValues
}

export type ZfsArcMetrics = {
  sizeBytes?: MetricValues
  targetBytes?: MetricValues
  maxBytes?: MetricValues
  minBytes?: MetricValues
  dataBytes?: MetricValues
  metadataBytes?: MetricValues
  l2arcSizeBytes?: MetricValues
  hitRatio?: MetricValues
  missesPerSecond?: MetricValues
}

export type ZfsPoolMetrics = {
  pool: string
  health: string
  scanState: string
  capacityPercent?: MetricValues
  allocatedBytes?: MetricValues
  freeBytes?: MetricValues
  totalBytes?: MetricValues
  fragmentationPercent?: MetricValues
  scanPercent?: MetricValues
  readBps?: MetricValues
  writeBps?: MetricValues
  readIops?: MetricValues
  writeIops?: MetricValues
  checksumErrors?: MetricValues
}

export type MdArrayMetrics = {
  array: string
  level: string
  syncAction?: string
  degraded?: MetricValues
  disksTotal?: MetricValues
  disksActive?: MetricValues
  disksFailed?: MetricValues
  syncPercent?: MetricValues
  syncSpeedKbps?: MetricValues
  syncFinishMinutes?: MetricValues
}

export type TcpConnectionMetrics = {
  state: string
  connections?: MetricValues
}

export type ServerMetricsResponse = {
  id: number
  from: number
  to: number
  step: number | null
  timestamps: number[] | null
  host?: HostMetrics | null
  psi?: PsiMetrics | null
  cpuCores?: CpuCoreMetrics[] | null
  disks?: DiskMetrics[] | null
  networks?: NetworkMetrics[] | null
  gpus?: GpuMetrics[] | null
  smartDevices?: SmartDeviceMetrics[] | null
  containers?: ContainerMetrics[] | null
  temperatures?: TemperatureMetrics[] | null
  zfsArc?: ZfsArcMetrics | null
  zfsPools?: ZfsPoolMetrics[] | null
  mdArrays?: MdArrayMetrics[] | null
  tcpConnections?: TcpConnectionMetrics[] | null
}

export function getUserServerMetrics(
  serverId: number,
  window: MetricTimeWindow
): Promise<ServerMetricsResponse> {
  const { from, to } = metricTimeWindowToEpochWindow(window)
  const params = new URLSearchParams({
    from: String(from),
    to: String(to),
  })
  return apiFetch<ServerMetricsResponse>(
    `/v1/user/servers/${serverId}/metrics?${params}`
  )
}
