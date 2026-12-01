package cc.fascinated.monitor.metrics.server.series;

import cc.fascinated.monitor.metrics.shared.domain.AlertInfo;
import cc.fascinated.monitor.metrics.shared.domain.AlertOperator;
import cc.fascinated.monitor.metrics.shared.domain.AlertUnit;
import cc.fascinated.monitor.metrics.server.model.ExtractedSeries;
import cc.fascinated.monitor.metrics.server.model.MetricFamily;
import cc.fascinated.monitor.metrics.server.model.VmGaugeSeries;
import cc.fascinated.monitor.metrics.server.model.VmMetricDescriptor;
import cc.fascinated.monitor.metrics.server.model.VmMetricFamily;
import cc.fascinated.monitor.metrics.vm.write.MetricWriteContext;
import cc.fascinated.monitor.server.ingest.payload.MdArrayMetric;
import lombok.Getter;
import lombok.experimental.Accessors;
import org.jetbrains.annotations.Nullable;

import java.util.function.Function;

/** Software RAID (md) array health, membership and resync progress. */
@Getter
@Accessors(fluent = true)
public enum MdArraySeries implements VmMetricFamily, ExtractedSeries<MdArrayMetric> {
    DEGRADED("monitor_md_array_degraded",
            AlertInfo.of("RAID array degraded", AlertUnit.COUNT, AlertOperator.MORE_THAN, 0), (MdArrayMetric array) -> VmGaugeSeries.flag(array.degraded())),
    DISKS_TOTAL("monitor_md_array_disks_total", MdArrayMetric::disksTotal),
    DISKS_ACTIVE("monitor_md_array_disks_active", MdArrayMetric::disksActive),
    DISKS_FAILED("monitor_md_array_disks_failed",
            AlertInfo.of("RAID array failed disks", AlertUnit.COUNT, AlertOperator.MORE_THAN, 0), MdArrayMetric::disksFailed),
    SYNC_PERCENT("monitor_md_array_sync_percent", MdArrayMetric::syncPercent),
    SYNC_SPEED_KBPS("monitor_md_array_sync_speed_kbps", MdArrayMetric::syncSpeedKBps),
    SYNC_FINISH_MINUTES("monitor_md_array_sync_finish_minutes", MdArrayMetric::syncFinishMinutes);

    private final VmMetricDescriptor descriptor;
    private final Function<MdArrayMetric, Number> extractor;

    MdArraySeries(String metricName, Function<MdArrayMetric, Number> extractor) {
        this(metricName, null, extractor);
    }

    MdArraySeries(String metricName, @Nullable AlertInfo alertInfo, Function<MdArrayMetric, Number> extractor) {
        this.extractor = extractor;
        this.descriptor = new VmMetricDescriptor(metricName, alertInfo, MetricFamily.MD_ARRAY, "monitor_md_array_");
    }

    /** Writes one array's health and resync gauges under its array, level and sync-action labels. */
    public static void write(MetricWriteContext ctx, MdArrayMetric array) {
        MetricWriteContext labeled = ctx.withLabel("array", array.name())
                .withLabel("level", array.level());
        if (array.syncAction() != null) {
            labeled = labeled.withLabel("sync_action", array.syncAction());
        }
        ExtractedSeries.writeAll(labeled, values(), array);
    }
}
