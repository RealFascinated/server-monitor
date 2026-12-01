import {
  Activity,
  Cable,
  Container,
  Cpu,
  Database,
  Disc,
  Gauge,
  Gpu,
  HardDrive,
  HeartPulse,
  MemoryStick,
  Network,
  Thermometer,
} from "lucide-react"

import type { ServerMetricsResponse } from "@/lib/api/user/metrics"
import { createMetricsSectionBuilder } from "@/lib/metrics/sections/builder"
import { addChartSection } from "@/lib/metrics/sections/chart-section"
import { metricSectionId } from "@/lib/metrics/sections/id"
import { getLatestValue, chartSeries } from "@/lib/metrics/series"
import type { MetricsSectionNode } from "@/lib/metrics/sections/types"
import {
  containerCharts,
  diskCharts,
  gpuCharts,
  hostCpuCharts,
  hostHardwareCharts,
  hostMemoryCharts,
  hostSystemCharts,
  hostConntrackCharts,
  hostTcpQualityCharts,
  mdArrayCharts,
  networkCharts,
  psiCharts,
  smartCharts,
  tcpCharts,
  zfsPoolCharts,
} from "@/lib/metrics/sections/server/charts"
import type { TemperatureUnit } from "@/lib/metrics/temperature"
import type { MetricsTimeGrid } from "@/lib/metrics/timestamps"
import {
  formatCount,
  formatMemoryBytes,
  formatPercentValue,
} from "@/lib/formatter"

function buildServerMetricSections(
  metrics: ServerMetricsResponse,
  timeGrid: MetricsTimeGrid,
  temperatureUnit: TemperatureUnit
): MetricsSectionNode[] {
  const host = metrics.host ?? {}
  const builder = createMetricsSectionBuilder()

  addChartSection(builder, {
    title: "CPU",
    icon: Cpu,
    charts: hostCpuCharts(host, metrics.cpuCores),
    timeGrid,
  })

  addChartSection(builder, {
    title: "Memory",
    icon: MemoryStick,
    charts: hostMemoryCharts(host),
    timeGrid,
  })

  addChartSection(builder, {
    title: "Stall pressure",
    collapsedByDefault: true,
    description: "Linux Pressure Stall Information",
    icon: Activity,
    charts: psiCharts(metrics.psi),
    timeGrid,
  })

  addChartSection(builder, {
    title: "System",
    collapsedByDefault: true,
    icon: Gauge,
    charts: hostSystemCharts(host),
    timeGrid,
  })

  addChartSection(builder, {
    title: "Hardware",
    icon: Thermometer,
    charts: hostHardwareCharts(host, metrics.temperatures, temperatureUnit),
    timeGrid,
  })

  builder.group({ id: "disks", title: "Disk", icon: HardDrive }, (group) => {
    for (const disk of metrics.disks ?? []) {
      const usedBytes = getLatestValue(disk.usedBytes)
      const totalBytes = getLatestValue(disk.totalBytes)
      const navPercentTooltip =
        usedBytes != null && totalBytes != null
          ? `${formatMemoryBytes(usedBytes)} of ${formatMemoryBytes(totalBytes)}`
          : usedBytes != null
            ? formatMemoryBytes(usedBytes)
            : undefined

      addChartSection(group, {
        id: metricSectionId(`disk-${disk.disk}`),
        sectionKind: "Disk",
        title: disk.disk,
        navLabel: disk.disk,
        navPercent: getLatestValue(disk.usagePercent),
        navPercentTooltip,
        icon: HardDrive,
        charts: diskCharts(disk),
        timeGrid,
      })
    }
  })

  builder.group(
    { id: "networks", title: "Network", icon: Network },
    (group) => {
      group.group(
        { id: "network-interfaces", title: "Interfaces", icon: Network },
        (interfaces) => {
          for (const network of metrics.networks ?? []) {
            addChartSection(interfaces, {
              id: metricSectionId(`network-${network.interface}`),
              sectionKind: "Interface",
              title: network.interface,
              navLabel: network.interface,
              icon: Network,
              charts: networkCharts(network),
              timeGrid,
            })
          }
        }
      )

      addChartSection(group, {
        title: "TCP",
        icon: Cable,
        charts: tcpCharts(metrics.tcpConnections),
        timeGrid,
      })

      addChartSection(group, {
        title: "TCP quality",
        collapsedByDefault: true,
        icon: Cable,
        charts: hostTcpQualityCharts(host),
        timeGrid,
      })

      addChartSection(group, {
        title: "Connection tracking",
        collapsedByDefault: true,
        icon: Network,
        charts: hostConntrackCharts(host),
        timeGrid,
      })
    }
  )

  builder.group({ id: "gpus", title: "GPU", icon: Gpu }, (group) => {
    for (const gpu of metrics.gpus ?? []) {
      addChartSection(group, {
        id: metricSectionId(`${gpu.gpu}-${gpu.deviceId}`),
        sectionKind: "GPU",
        title: gpu.gpu,
        navLabel: gpu.gpu,
        icon: Gpu,
        description: `${gpu.vendor} · ${gpu.deviceId}`,
        charts: gpuCharts(gpu, temperatureUnit),
        timeGrid,
      })
    }
  })

  builder.group(
    { id: "smart", title: "Disk health", icon: HeartPulse },
    (group) => {
      for (const disk of metrics.smartDevices ?? []) {
        addChartSection(group, {
          id: metricSectionId(`smart-${disk.device}`),
          sectionKind: "Disk",
          title: disk.device,
          navLabel: disk.device,
          icon: HeartPulse,
          description: disk.model || undefined,
          charts: smartCharts(disk, temperatureUnit),
          timeGrid,
        })
      }
    }
  )

  addChartSection(builder, {
    title: "Docker",
    icon: Container,
    charts: containerCharts(metrics.containers),
    timeGrid,
  })

  builder.group(
    { id: "zfs", title: "ZFS", icon: Disc, showChildCount: false },
    (zfs) => {
      if (metrics.zfsArc) {
        addChartSection(zfs, {
          title: "ARC",
          icon: Disc,
          charts: [
            {
              title: "ARC size",
              description:
                "ZFS adaptive replacement cache size vs target, max, and min limits.",
              series: [
                chartSeries("Size", metrics.zfsArc.sizeBytes),
                chartSeries("Target", metrics.zfsArc.targetBytes),
                chartSeries("Max", metrics.zfsArc.maxBytes),
                chartSeries("Min", metrics.zfsArc.minBytes),
              ],
              valueFormatter: formatMemoryBytes,
            },
            {
              title: "ARC composition",
              description: "Data, metadata, and L2ARC cache breakdown.",
              series: [
                chartSeries("Data", metrics.zfsArc.dataBytes),
                chartSeries("Metadata", metrics.zfsArc.metadataBytes),
                chartSeries("L2ARC", metrics.zfsArc.l2arcSizeBytes),
              ],
              valueFormatter: formatMemoryBytes,
            },
            {
              title: "ARC efficiency",
              description:
                "Cache misses per second. Hit ratio is on the right axis.",
              series: [
                chartSeries("Misses/s", metrics.zfsArc.missesPerSecond),
                chartSeries("Hit ratio", metrics.zfsArc.hitRatio, {
                  axis: "right",
                }),
              ],
              valueFormatter: formatCount,
              seriesFormatters: [
                (value) => `${formatCount(value)}/s`,
                formatPercentValue,
              ],
              rightYRange: { max: 100 },
              rightValueFormatter: formatPercentValue,
            },
          ],
          timeGrid,
        })
      }

      zfs.group(
        { id: "zfs-pools", title: "Pools", icon: Database },
        (group) => {
          for (const pool of metrics.zfsPools ?? []) {
            addChartSection(group, {
              id: metricSectionId(`zfs-pool-${pool.pool}`),
              sectionKind: "ZFS pool",
              title: pool.pool,
              navLabel: pool.pool,
              icon: Database,
              description: `Health: ${pool.health} · Scan: ${pool.scanState}`,
              charts: zfsPoolCharts(pool),
              timeGrid,
            })
          }
        }
      )
    }
  )

  builder.group(
    { id: "raid", title: "RAID", icon: Database, showChildCount: false },
    (raid) => {
      for (const array of metrics.mdArrays ?? []) {
        const sync = array.syncAction
        addChartSection(raid, {
          id: metricSectionId(`md-array-${array.array}`),
          sectionKind: "RAID array",
          title: array.array,
          navLabel: array.array,
          icon: Database,
          description: sync
            ? `Level: ${array.level} · Sync: ${sync}`
            : `Level: ${array.level}`,
          charts: mdArrayCharts(array),
          timeGrid,
        })
      }
    }
  )

  return builder.build()
}

export { buildServerMetricSections }
