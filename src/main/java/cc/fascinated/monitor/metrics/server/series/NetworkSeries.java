package cc.fascinated.monitor.metrics.server.series;

import cc.fascinated.monitor.metrics.shared.domain.AlertInfo;
import cc.fascinated.monitor.metrics.shared.domain.AlertOperator;
import cc.fascinated.monitor.metrics.shared.domain.AlertUnit;
import cc.fascinated.monitor.metrics.server.model.ExtractedSeries;
import cc.fascinated.monitor.metrics.server.model.MetricFamily;
import cc.fascinated.monitor.metrics.server.model.VmMetricDescriptor;
import cc.fascinated.monitor.metrics.server.model.VmMetricFamily;
import cc.fascinated.monitor.metrics.vm.write.MetricWriteContext;
import cc.fascinated.monitor.server.ingest.payload.InterfaceMetrics;
import lombok.Getter;
import lombok.experimental.Accessors;
import org.jetbrains.annotations.Nullable;

import java.util.function.Function;

/** Per-interface network throughput, packet, error and drop rates. */
@Getter
@Accessors(fluent = true)
public enum NetworkSeries implements VmMetricFamily, ExtractedSeries<InterfaceMetrics> {
    RX_BPS("monitor_net_rx_bps",
            AlertInfo.of("Network receive rate", AlertUnit.BYTES_PER_SECOND, AlertOperator.MORE_THAN, 104857600), InterfaceMetrics::rxBytesPerSecond),
    TX_BPS("monitor_net_tx_bps",
            AlertInfo.of("Network transmit rate", AlertUnit.BYTES_PER_SECOND, AlertOperator.MORE_THAN, 104857600), InterfaceMetrics::txBytesPerSecond),
    RX_PACKETS_PER_SECOND("monitor_net_rx_packets_per_second", InterfaceMetrics::rxPacketsPerSecond),
    TX_PACKETS_PER_SECOND("monitor_net_tx_packets_per_second", InterfaceMetrics::txPacketsPerSecond),
    RX_ERRORS_PER_SECOND("monitor_net_rx_errors_per_second",
            AlertInfo.of("Network receive errors", AlertUnit.COUNT, AlertOperator.MORE_THAN, 0), InterfaceMetrics::rxErrorsPerSecond),
    TX_ERRORS_PER_SECOND("monitor_net_tx_errors_per_second",
            AlertInfo.of("Network transmit errors", AlertUnit.COUNT, AlertOperator.MORE_THAN, 0), InterfaceMetrics::txErrorsPerSecond),
    RX_DROPS_PER_SECOND("monitor_net_rx_drops_per_second",
            AlertInfo.of("Network receive drops", AlertUnit.COUNT, AlertOperator.MORE_THAN, 0), InterfaceMetrics::rxDropsPerSecond),
    TX_DROPS_PER_SECOND("monitor_net_tx_drops_per_second",
            AlertInfo.of("Network transmit drops", AlertUnit.COUNT, AlertOperator.MORE_THAN, 0), InterfaceMetrics::txDropsPerSecond);

    private final VmMetricDescriptor descriptor;
    private final Function<InterfaceMetrics, Number> extractor;

    NetworkSeries(String metricName, Function<InterfaceMetrics, Number> extractor) {
        this(metricName, null, extractor);
    }

    NetworkSeries(String metricName, @Nullable AlertInfo alertInfo, Function<InterfaceMetrics, Number> extractor) {
        this.extractor = extractor;
        this.descriptor = new VmMetricDescriptor(metricName, alertInfo, MetricFamily.NETWORK, "monitor_net_");
    }

    /** Writes one interface's rate gauges under its interface label. */
    public static void write(MetricWriteContext ctx, InterfaceMetrics iface) {
        MetricWriteContext labeled = ctx.withLabel("interface", iface.interfaceName());
        ExtractedSeries.writeAll(labeled, values(), iface);
    }
}
