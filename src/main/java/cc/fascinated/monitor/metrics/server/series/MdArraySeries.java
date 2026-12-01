package cc.fascinated.monitor.metrics.server.series;

import cc.fascinated.monitor.metrics.shared.domain.AlertInfo;
import cc.fascinated.monitor.metrics.shared.domain.AlertOperator;
import cc.fascinated.monitor.metrics.shared.domain.AlertUnit;
import cc.fascinated.monitor.metrics.server.model.MetricFamily;
import cc.fascinated.monitor.metrics.server.model.VmMetricDescriptor;
import cc.fascinated.monitor.metrics.server.model.VmMetricFamily;
import cc.fascinated.monitor.metrics.vm.write.MetricWriteContext;
import cc.fascinated.monitor.agent.payload.MdArrayMetric;
import lombok.Getter;
import lombok.experimental.Accessors;
import org.jetbrains.annotations.Nullable;

/** Software RAID (md) array health, membership and resync progress. */
@Getter
@Accessors(fluent = true)
public enum MdArraySeries implements VmMetricFamily {
    DEGRADED("monitor_md_array_degraded",
            AlertInfo.of("RAID array degraded", AlertUnit.COUNT, AlertOperator.MORE_THAN, 0)),
    DISKS_TOTAL("monitor_md_array_disks_total"),
    DISKS_ACTIVE("monitor_md_array_disks_active"),
    DISKS_FAILED("monitor_md_array_disks_failed",
            AlertInfo.of("RAID array failed disks", AlertUnit.COUNT, AlertOperator.MORE_THAN, 0)),
    SYNC_PERCENT("monitor_md_array_sync_percent"),
    SYNC_SPEED_KBPS("monitor_md_array_sync_speed_kbps"),
    SYNC_FINISH_MINUTES("monitor_md_array_sync_finish_minutes");

    private final VmMetricDescriptor descriptor;

    MdArraySeries(String metricName) {
        this(metricName, null);
    }

    MdArraySeries(String metricName, @Nullable AlertInfo alertInfo) {
        this.descriptor = new VmMetricDescriptor(metricName, alertInfo, MetricFamily.MD_ARRAY, "monitor_md_array_");
    }

    /** Writes one array's health and resync gauges under its array, level and sync-action labels. */
    public static void write(MetricWriteContext ctx, MdArrayMetric array) {
        MetricWriteContext labeled = ctx.withLabel("array", array.name())
                .withLabel("level", array.level());
        if (array.syncAction() != null) {
            labeled = labeled.withLabel("sync_action", array.syncAction());
        }
        DEGRADED.writeNullable(labeled, array.degraded() == null ? null : (array.degraded() ? 1L : 0L));
        DISKS_TOTAL.writeNullable(labeled, array.disksTotal());
        DISKS_ACTIVE.writeNullable(labeled, array.disksActive());
        DISKS_FAILED.writeNullable(labeled, array.disksFailed());
        SYNC_PERCENT.writeNullable(labeled, array.syncPercent());
        SYNC_SPEED_KBPS.writeNullable(labeled, array.syncSpeedKBps());
        SYNC_FINISH_MINUTES.writeNullable(labeled, array.syncFinishMinutes());
    }
}
