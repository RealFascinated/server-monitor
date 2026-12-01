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
import cc.fascinated.monitor.server.ingest.payload.ZfsPoolMetric;
import lombok.Getter;
import lombok.experimental.Accessors;
import org.jetbrains.annotations.Nullable;

import java.util.function.Function;

/** ZFS pool capacity, fragmentation, scan progress and I/O rates. */
@Getter
@Accessors(fluent = true)
public enum ZfsPoolSeries implements VmMetricFamily, ExtractedSeries<ZfsPoolMetric> {
    CAPACITY_PERCENT("monitor_zfs_pool_capacity_percent",
            AlertInfo.of("ZFS pool capacity", AlertUnit.PERCENT, AlertOperator.MORE_THAN, 85), ZfsPoolMetric::capacityPercent),
    ALLOCATED_BYTES("monitor_zfs_pool_allocated_bytes", ZfsPoolMetric::allocatedBytes),
    FREE_BYTES("monitor_zfs_pool_free_bytes", ZfsPoolMetric::freeBytes),
    TOTAL_BYTES("monitor_zfs_pool_total_bytes", ZfsPoolMetric::totalBytes),
    FRAGMENTATION_PERCENT("monitor_zfs_pool_fragmentation_percent",
            AlertInfo.of("ZFS pool fragmentation", AlertUnit.PERCENT, AlertOperator.MORE_THAN, 80), ZfsPoolMetric::fragmentationPercent),
    SCAN_PERCENT("monitor_zfs_pool_scan_percent", ZfsPoolMetric::scanPercent),
    READ_BPS("monitor_zfs_pool_read_bps", ZfsPoolMetric::readBps),
    WRITE_BPS("monitor_zfs_pool_write_bps", ZfsPoolMetric::writeBps),
    READ_IOPS("monitor_zfs_pool_read_iops", ZfsPoolMetric::readIops),
    WRITE_IOPS("monitor_zfs_pool_write_iops", ZfsPoolMetric::writeIops),
    CHECKSUM_ERRORS("monitor_zfs_pool_checksum_errors",
            AlertInfo.of("ZFS checksum errors", AlertUnit.COUNT, AlertOperator.MORE_THAN, 0), ZfsPoolMetric::checksumErrors);

    private final VmMetricDescriptor descriptor;
    private final Function<ZfsPoolMetric, Number> extractor;

    ZfsPoolSeries(String metricName, Function<ZfsPoolMetric, Number> extractor) {
        this(metricName, null, extractor);
    }

    ZfsPoolSeries(String metricName, @Nullable AlertInfo alertInfo, Function<ZfsPoolMetric, Number> extractor) {
        this.extractor = extractor;
        this.descriptor = new VmMetricDescriptor(metricName, alertInfo, MetricFamily.ZFS_POOL, "monitor_zfs_pool_");
    }

    /** Writes one pool's gauges under its pool, health and scan-state labels. */
    public static void write(MetricWriteContext ctx, ZfsPoolMetric pool) {
        MetricWriteContext labeled = ctx.withLabel("pool", pool.poolName())
                .withLabel("health", pool.health())
                .withLabel("scan_state", pool.scanState());
        ExtractedSeries.writeAll(labeled, values(), pool);
    }
}
