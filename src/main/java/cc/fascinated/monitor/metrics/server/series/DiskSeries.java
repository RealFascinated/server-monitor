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
import cc.fascinated.monitor.server.ingest.payload.DiskMetric;
import lombok.Getter;
import lombok.experimental.Accessors;
import org.jetbrains.annotations.Nullable;

import java.util.function.Function;

/** Disk capacity, usage and I/O gauges, one set per mount point. */
@Getter
@Accessors(fluent = true)
public enum DiskSeries implements VmMetricFamily, ExtractedSeries<DiskMetric> {
    USAGE_PERCENT("monitor_disk_usage_percent",
            AlertInfo.of("Disk usage", AlertUnit.PERCENT, AlertOperator.MORE_THAN, 90).asDefault(300, AlertSeverity.WARNING),
            (DiskMetric disk) -> disk.usedBytes() != null && disk.totalBytes() != null && disk.totalBytes() > 0
                    ? (Double) (disk.usedBytes() * 100.0 / disk.totalBytes()) : null),
    USED_BYTES("monitor_disk_used_bytes", DiskMetric::usedBytes),
    TOTAL_BYTES("monitor_disk_total_bytes", DiskMetric::totalBytes),
    IO_READ_BPS("monitor_disk_io_read_bps", DiskMetric::ioReadBytesPerSecond),
    IO_WRITE_BPS("monitor_disk_io_write_bps", DiskMetric::ioWriteBytesPerSecond),
    IO_USAGE_PCT("monitor_disk_io_usage_pct",
            AlertInfo.of("Disk I/O utilisation", AlertUnit.PERCENT, AlertOperator.MORE_THAN, 90), DiskMetric::ioUsagePercent),
    IO_WAIT_MS("monitor_disk_io_wait_ms",
            AlertInfo.of("Disk I/O wait", AlertUnit.MILLISECONDS, AlertOperator.MORE_THAN, 100), DiskMetric::ioWaitMilliseconds),
    INODE_USED("monitor_disk_inode_used", DiskMetric::inodeUsed),
    INODE_TOTAL("monitor_disk_inode_total", DiskMetric::inodeTotal),
    READ_IOPS("monitor_disk_read_iops", DiskMetric::readIops),
    WRITE_IOPS("monitor_disk_write_iops", DiskMetric::writeIops),
    READ_LATENCY_MS("monitor_disk_read_latency_ms",
            AlertInfo.of("Disk read latency", AlertUnit.MILLISECONDS, AlertOperator.MORE_THAN, 100), DiskMetric::readLatencyMs),
    WRITE_LATENCY_MS("monitor_disk_write_latency_ms",
            AlertInfo.of("Disk write latency", AlertUnit.MILLISECONDS, AlertOperator.MORE_THAN, 100), DiskMetric::writeLatencyMs);

    private final VmMetricDescriptor descriptor;
    private final Function<DiskMetric, Number> extractor;

    DiskSeries(String metricName, Function<DiskMetric, Number> extractor) {
        this(metricName, null, extractor);
    }

    DiskSeries(String metricName, @Nullable AlertInfo alertInfo, Function<DiskMetric, Number> extractor) {
        this.extractor = extractor;
        this.descriptor = new VmMetricDescriptor(metricName, alertInfo, MetricFamily.DISK, "monitor_disk_");
    }

    /** Writes one disk's capacity, derived usage ratio and I/O gauges under its disk label. */
    public static void write(MetricWriteContext ctx, DiskMetric disk) {
        MetricWriteContext labeled = ctx.withLabel("disk", disk.diskName());
        ExtractedSeries.writeAll(labeled, values(), disk);
    }
}
