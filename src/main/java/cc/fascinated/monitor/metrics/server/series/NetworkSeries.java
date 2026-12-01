package cc.fascinated.monitor.metrics.server.series;

import cc.fascinated.monitor.metrics.shared.domain.AlertInfo;
import cc.fascinated.monitor.metrics.shared.domain.AlertOperator;
import cc.fascinated.monitor.metrics.shared.domain.AlertUnit;
import cc.fascinated.monitor.metrics.server.model.MetricFamily;
import cc.fascinated.monitor.metrics.server.model.VmMetricDescriptor;
import cc.fascinated.monitor.metrics.server.model.VmMetricFamily;
import cc.fascinated.monitor.metrics.vm.write.MetricWriteContext;
import cc.fascinated.monitor.agent.payload.InterfaceMetrics;
import lombok.Getter;
import lombok.experimental.Accessors;
import org.jetbrains.annotations.Nullable;

/** Per-interface network throughput, packet, error and drop rates. */
@Getter
@Accessors(fluent = true)
public enum NetworkSeries implements VmMetricFamily {
    RX_BPS("monitor_net_rx_bps",
            AlertInfo.of("Network receive rate", AlertUnit.BYTES_PER_SECOND, AlertOperator.MORE_THAN, 104857600)),
    TX_BPS("monitor_net_tx_bps",
            AlertInfo.of("Network transmit rate", AlertUnit.BYTES_PER_SECOND, AlertOperator.MORE_THAN, 104857600)),
    RX_PACKETS_PER_SECOND("monitor_net_rx_packets_per_second"),
    TX_PACKETS_PER_SECOND("monitor_net_tx_packets_per_second"),
    RX_ERRORS_PER_SECOND("monitor_net_rx_errors_per_second",
            AlertInfo.of("Network receive errors", AlertUnit.COUNT, AlertOperator.MORE_THAN, 0)),
    TX_ERRORS_PER_SECOND("monitor_net_tx_errors_per_second",
            AlertInfo.of("Network transmit errors", AlertUnit.COUNT, AlertOperator.MORE_THAN, 0)),
    RX_DROPS_PER_SECOND("monitor_net_rx_drops_per_second",
            AlertInfo.of("Network receive drops", AlertUnit.COUNT, AlertOperator.MORE_THAN, 0)),
    TX_DROPS_PER_SECOND("monitor_net_tx_drops_per_second",
            AlertInfo.of("Network transmit drops", AlertUnit.COUNT, AlertOperator.MORE_THAN, 0));

    private final VmMetricDescriptor descriptor;

    NetworkSeries(String metricName) {
        this(metricName, null);
    }

    NetworkSeries(String metricName, @Nullable AlertInfo alertInfo) {
        this.descriptor = new VmMetricDescriptor(metricName, alertInfo, MetricFamily.NETWORK, "monitor_net_");
    }

    /** Writes one interface's rate gauges under its interface label. */
    public static void write(MetricWriteContext ctx, InterfaceMetrics iface) {
        MetricWriteContext labeled = ctx.withLabel("interface", iface.interfaceName());
        RX_BPS.writeNullable(labeled, iface.rxBytesPerSecond());
        TX_BPS.writeNullable(labeled, iface.txBytesPerSecond());
        RX_PACKETS_PER_SECOND.writeNullable(labeled, iface.rxPacketsPerSecond());
        TX_PACKETS_PER_SECOND.writeNullable(labeled, iface.txPacketsPerSecond());
        RX_ERRORS_PER_SECOND.writeNullable(labeled, iface.rxErrorsPerSecond());
        TX_ERRORS_PER_SECOND.writeNullable(labeled, iface.txErrorsPerSecond());
        RX_DROPS_PER_SECOND.writeNullable(labeled, iface.rxDropsPerSecond());
        TX_DROPS_PER_SECOND.writeNullable(labeled, iface.txDropsPerSecond());
    }
}
