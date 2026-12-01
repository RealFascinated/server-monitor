package cc.fascinated.monitor.metrics.server.series;

import cc.fascinated.monitor.metrics.shared.domain.AlertInfo;
import cc.fascinated.monitor.metrics.shared.domain.AlertOperator;
import cc.fascinated.monitor.metrics.shared.domain.AlertSeverity;
import cc.fascinated.monitor.metrics.shared.domain.AlertUnit;
import cc.fascinated.monitor.metrics.server.model.ExtractedSeries;
import cc.fascinated.monitor.metrics.server.model.MetricFamily;
import cc.fascinated.monitor.metrics.server.model.VmGaugeSeries;
import cc.fascinated.monitor.metrics.server.model.VmMetricDescriptor;
import cc.fascinated.monitor.metrics.server.model.VmMetricFamily;
import cc.fascinated.monitor.metrics.vm.write.MetricWriteContext;
import cc.fascinated.monitor.server.ingest.payload.SmartMetric;
import lombok.Getter;
import lombok.experimental.Accessors;
import org.jetbrains.annotations.Nullable;

import java.util.function.Function;

/** S.M.A.R.T. health, temperature and failure indicators per drive. */
@Getter
@Accessors(fluent = true)
public enum SmartSeries implements VmMetricFamily, ExtractedSeries<SmartMetric> {
    HEALTH_PASSED("monitor_smart_health_passed",
            AlertInfo.of("Drive health", AlertUnit.STATE, AlertOperator.LESS_THAN, 1).asDefault(0, AlertSeverity.CRITICAL), (SmartMetric disk) -> VmGaugeSeries.flag(disk.healthPassed())),
    TEMPERATURE_CELSIUS("monitor_smart_temperature_celsius",
            AlertInfo.of("Drive temperature", AlertUnit.TEMPERATURE, AlertOperator.MORE_THAN, 60).asDefault(300, AlertSeverity.WARNING), SmartMetric::temperatureCelsius),
    POWER_ON_HOURS("monitor_smart_power_on_hours", SmartMetric::powerOnHours),
    POWER_CYCLE_COUNT("monitor_smart_power_cycle_count", SmartMetric::powerCycleCount),
    REALLOCATED_SECTORS("monitor_smart_reallocated_sectors",
            AlertInfo.of("Reallocated sectors", AlertUnit.COUNT, AlertOperator.MORE_THAN, 0).asDefault(0, AlertSeverity.WARNING), SmartMetric::reallocatedSectors),
    REALLOCATED_EVENTS("monitor_smart_reallocated_events", SmartMetric::reallocatedEvents),
    PENDING_SECTORS("monitor_smart_pending_sectors",
            AlertInfo.of("Pending sectors", AlertUnit.COUNT, AlertOperator.MORE_THAN, 0).asDefault(0, AlertSeverity.WARNING), SmartMetric::pendingSectors),
    REPORTED_UNCORRECT("monitor_smart_reported_uncorrect",
            AlertInfo.of("Reported uncorrectable errors", AlertUnit.COUNT, AlertOperator.MORE_THAN, 0).asDefault(0, AlertSeverity.WARNING), SmartMetric::reportedUncorrect),
    OFFLINE_UNCORRECTABLE("monitor_smart_offline_uncorrectable",
            AlertInfo.of("Offline uncorrectable sectors", AlertUnit.COUNT, AlertOperator.MORE_THAN, 0).asDefault(0, AlertSeverity.WARNING), SmartMetric::offlineUncorrectable),
    UDMA_CRC_ERRORS("monitor_smart_udma_crc_errors",
            AlertInfo.of("UDMA CRC errors", AlertUnit.COUNT, AlertOperator.MORE_THAN, 0).asDefault(0, AlertSeverity.WARNING), SmartMetric::udmaCrcErrors),
    LOAD_CYCLE_COUNT("monitor_smart_load_cycle_count", SmartMetric::loadCycleCount),
    START_STOP_COUNTS("monitor_smart_start_stop_counts", SmartMetric::startStopCounts),
    POWER_OFF_RETRACTS("monitor_smart_power_off_retracts", SmartMetric::powerOffRetracts),
    HELIUM_PERCENT("monitor_smart_helium_percent", SmartMetric::heliumPercent),
    ERROR_LOG_ENTRIES("monitor_smart_error_log_entries",
            AlertInfo.of("Drive error log entries", AlertUnit.COUNT, AlertOperator.MORE_THAN, 0), SmartMetric::errorLogEntries),
    ENDURANCE_USED_PERCENT("monitor_smart_endurance_used_percent",
            AlertInfo.of("Drive endurance used", AlertUnit.PERCENT, AlertOperator.MORE_THAN, 90).asDefault(0, AlertSeverity.WARNING), SmartMetric::enduranceUsedPercent),
    PERCENTAGE_USED("monitor_smart_percentage_used",
            AlertInfo.of("NVMe life used", AlertUnit.PERCENT, AlertOperator.MORE_THAN, 90).asDefault(0, AlertSeverity.WARNING), SmartMetric::percentageUsed),
    AVAILABLE_SPARE("monitor_smart_available_spare",
            AlertInfo.of("NVMe available spare", AlertUnit.PERCENT, AlertOperator.LESS_THAN, 10).asDefault(0, AlertSeverity.WARNING), SmartMetric::availableSpare),
    MEDIA_ERRORS("monitor_smart_media_errors",
            AlertInfo.of("NVMe media errors", AlertUnit.COUNT, AlertOperator.MORE_THAN, 0).asDefault(0, AlertSeverity.WARNING), SmartMetric::mediaErrors),
    UNSAFE_SHUTDOWNS("monitor_smart_unsafe_shutdowns", SmartMetric::unsafeShutdowns),
    DATA_WRITTEN_BYTES("monitor_smart_data_written_bytes", SmartMetric::dataWrittenBytes),
    DATA_READ_BYTES("monitor_smart_data_read_bytes", SmartMetric::dataReadBytes);

    private final VmMetricDescriptor descriptor;
    private final Function<SmartMetric, Number> extractor;

    SmartSeries(String metricName, Function<SmartMetric, Number> extractor) {
        this(metricName, null, extractor);
    }

    SmartSeries(String metricName, @Nullable AlertInfo alertInfo, Function<SmartMetric, Number> extractor) {
        this.extractor = extractor;
        this.descriptor = new VmMetricDescriptor(metricName, alertInfo, MetricFamily.SMART, "monitor_smart_");
    }

    /** Writes one drive's S.M.A.R.T. gauges under its device and model labels. */
    public static void write(MetricWriteContext ctx, SmartMetric disk) {
        MetricWriteContext labeled = ctx.withLabel("device", disk.device()).withLabel("model", disk.model());
        ExtractedSeries.writeAll(labeled, values(), disk);
    }
}
