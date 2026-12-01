package cc.fascinated.monitor.metrics.server.series;

import cc.fascinated.monitor.metrics.shared.domain.AlertInfo;
import cc.fascinated.monitor.metrics.server.model.ExtractedSeries;
import cc.fascinated.monitor.metrics.server.model.MetricFamily;
import cc.fascinated.monitor.metrics.server.model.VmMetricDescriptor;
import cc.fascinated.monitor.metrics.server.model.VmMetricFamily;
import cc.fascinated.monitor.metrics.vm.write.MetricWriteContext;
import cc.fascinated.monitor.server.ingest.payload.ZfsArcMetrics;
import lombok.Getter;
import lombok.experimental.Accessors;
import org.jetbrains.annotations.Nullable;

import java.util.function.Function;

/** ZFS ARC cache size, hit ratio and miss rate. */
@Getter
@Accessors(fluent = true)
public enum ZfsArcSeries implements VmMetricFamily, ExtractedSeries<ZfsArcMetrics> {
    ARC_SIZE_BYTES("monitor_zfs_arc_size_bytes", ZfsArcMetrics::arcSizeBytes),
    ARC_TARGET_BYTES("monitor_zfs_arc_target_bytes", ZfsArcMetrics::arcTargetBytes),
    ARC_MAX_BYTES("monitor_zfs_arc_max_bytes", ZfsArcMetrics::arcMaxBytes),
    ARC_MIN_BYTES("monitor_zfs_arc_min_bytes", ZfsArcMetrics::arcMinBytes),
    ARC_DATA_BYTES("monitor_zfs_arc_data_bytes", ZfsArcMetrics::arcDataBytes),
    ARC_METADATA_BYTES("monitor_zfs_arc_metadata_bytes", ZfsArcMetrics::arcMetadataBytes),
    L2ARC_SIZE_BYTES("monitor_zfs_arc_l2arc_size_bytes", ZfsArcMetrics::l2arcSizeBytes),
    ARC_HIT_RATIO("monitor_zfs_arc_hit_ratio", ZfsArcMetrics::arcHitRatio),
    ARC_MISSES_PER_SECOND("monitor_zfs_arc_misses_per_second", ZfsArcMetrics::arcMissesPerSecond);

    private final VmMetricDescriptor descriptor;
    private final Function<ZfsArcMetrics, Number> extractor;

    ZfsArcSeries(String metricName, Function<ZfsArcMetrics, Number> extractor) {
        this(metricName, null, extractor);
    }

    ZfsArcSeries(String metricName, @Nullable AlertInfo alertInfo, Function<ZfsArcMetrics, Number> extractor) {
        this.extractor = extractor;
        this.descriptor = new VmMetricDescriptor(metricName, alertInfo, MetricFamily.ZFS_ARC, "monitor_zfs_arc_");
    }

    /** Writes one ARC sample. */
    public static void write(MetricWriteContext ctx, ZfsArcMetrics arc) {
        ExtractedSeries.writeAll(ctx, values(), arc);
    }
}
