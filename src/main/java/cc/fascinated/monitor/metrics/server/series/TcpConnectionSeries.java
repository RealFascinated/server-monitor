package cc.fascinated.monitor.metrics.server.series;

import cc.fascinated.monitor.metrics.shared.domain.AlertInfo;
import cc.fascinated.monitor.metrics.shared.domain.AlertOperator;
import cc.fascinated.monitor.metrics.shared.domain.AlertUnit;
import cc.fascinated.monitor.metrics.server.model.MetricFamily;
import cc.fascinated.monitor.metrics.server.model.VmMetricDescriptor;
import cc.fascinated.monitor.metrics.server.model.VmMetricFamily;
import cc.fascinated.monitor.metrics.vm.write.MetricWriteContext;
import cc.fascinated.monitor.agent.payload.TcpConnectionMetric;
import lombok.Getter;
import lombok.experimental.Accessors;
import org.jetbrains.annotations.Nullable;

/** TCP connection counts grouped by socket state. */
@Getter
@Accessors(fluent = true)
public enum TcpConnectionSeries implements VmMetricFamily {
    CONNECTIONS("monitor_tcp_connections",
            AlertInfo.of("TCP connections", AlertUnit.COUNT, AlertOperator.MORE_THAN, 10000));

    private final VmMetricDescriptor descriptor;

    TcpConnectionSeries(String metricName) {
        this(metricName, null);
    }

    TcpConnectionSeries(String metricName, @Nullable AlertInfo alertInfo) {
        this.descriptor = new VmMetricDescriptor(metricName, alertInfo, MetricFamily.TCP, "monitor_tcp_");
    }

    /** Writes the connection count for one socket state. */
    public static void write(MetricWriteContext ctx, TcpConnectionMetric metric) {
        CONNECTIONS.write(ctx.withLabel("state", metric.state()), metric.count());
    }
}
