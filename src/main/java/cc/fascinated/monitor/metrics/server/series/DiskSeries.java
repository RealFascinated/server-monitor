package cc.fascinated.monitor.metrics.server.series;

import cc.fascinated.monitor.metrics.shared.domain.AlertInfo;
import cc.fascinated.monitor.metrics.shared.domain.AlertOperator;
import cc.fascinated.monitor.metrics.shared.domain.AlertSeverity;
import cc.fascinated.monitor.metrics.shared.domain.AlertUnit;
import cc.fascinated.monitor.metrics.server.model.MetricFamily;
import cc.fascinated.monitor.metrics.server.model.VmMetricDescriptor;
import cc.fascinated.monitor.metrics.server.model.VmMetricFamily;
import cc.fascinated.monitor.metrics.vm.write.MetricWriteContext;
import cc.fascinated.monitor.agent.payload.DiskMetric;
import lombok.Getter;
import lombok.experimental.Accessors;
import org.jetbrains.annotations.Nullable;

/** Disk capacity, usage and I/O gauges, one set per mount point. */
@Getter
@Accessors(fluent = true)
public enum DiskSeries implements VmMetricFamily {
    USAGE_PERCENT("monitor_disk_usage_percent",
            AlertInfo.of("Disk usage", AlertUnit.PERCENT, AlertOperator.MORE_THAN, 90).asDefault(300, AlertSeverity.WARNING)),
    USED_BYTES("monitor_disk_used_bytes"),
    TOTAL_BYTES("monitor_disk_total_bytes"),
    IO_READ_BPS("monitor_disk_io_read_bps"),
    IO_WRITE_BPS("monitor_disk_io_write_bps"),
    IO_USAGE_PCT("monitor_disk_io_usage_pct",
            AlertInfo.of("Disk I/O utilisation", AlertUnit.PERCENT, AlertOperator.MORE_THAN, 90)),
    IO_WAIT_MS("monitor_disk_io_wait_ms",
            AlertInfo.of("Disk I/O wait", AlertUnit.MILLISECONDS, AlertOperator.MORE_THAN, 100)),
    INODE_USED("monitor_disk_inode_used"),
    INODE_TOTAL("monitor_disk_inode_total"),
    READ_IOPS("monitor_disk_read_iops"),
    WRITE_IOPS("monitor_disk_write_iops"),
    READ_LATENCY_MS("monitor_disk_read_latency_ms",
            AlertInfo.of("Disk read latency", AlertUnit.MILLISECONDS, AlertOperator.MORE_THAN, 100)),
    WRITE_LATENCY_MS("monitor_disk_write_latency_ms",
            AlertInfo.of("Disk write latency", AlertUnit.MILLISECONDS, AlertOperator.MORE_THAN, 100));

    private final VmMetricDescriptor descriptor;

    DiskSeries(String metricName) {
        this(metricName, null);
    }

    DiskSeries(String metricName, @Nullable AlertInfo alertInfo) {
        this.descriptor = new VmMetricDescriptor(metricName, alertInfo, MetricFamily.DISK, "monitor_disk_");
    }

    /** Writes one disk's capacity, derived usage ratio and I/O gauges under its disk label. */
    public static void write(MetricWriteContext ctx, DiskMetric disk) {
        MetricWriteContext labeled = ctx.withLabel("disk", disk.diskName());
        USED_BYTES.writeNullable(labeled, disk.usedBytes());
        TOTAL_BYTES.writeNullable(labeled, disk.totalBytes());
        Long used = disk.usedBytes();
        Long total = disk.totalBytes();
        if (used != null && total != null && total > 0) {
            USAGE_PERCENT.write(labeled, used * 100.0 / total);
        }
        IO_READ_BPS.writeNullable(labeled, disk.ioReadBytesPerSecond());
        IO_WRITE_BPS.writeNullable(labeled, disk.ioWriteBytesPerSecond());
        IO_USAGE_PCT.writeNullable(labeled, disk.ioUsagePercent());
        IO_WAIT_MS.writeNullable(labeled, disk.ioWaitMilliseconds());
        INODE_USED.writeNullable(labeled, disk.inodeUsed());
        INODE_TOTAL.writeNullable(labeled, disk.inodeTotal());
        READ_IOPS.writeNullable(labeled, disk.readIops());
        WRITE_IOPS.writeNullable(labeled, disk.writeIops());
        READ_LATENCY_MS.writeNullable(labeled, disk.readLatencyMs());
        WRITE_LATENCY_MS.writeNullable(labeled, disk.writeLatencyMs());
    }
}
