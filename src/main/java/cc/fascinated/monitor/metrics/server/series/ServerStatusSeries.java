package cc.fascinated.monitor.metrics.server.series;

import cc.fascinated.monitor.metrics.shared.domain.AlertInfo;
import cc.fascinated.monitor.metrics.shared.domain.AlertOperator;
import cc.fascinated.monitor.metrics.shared.domain.AlertSeverity;
import cc.fascinated.monitor.metrics.shared.domain.AlertUnit;
import cc.fascinated.monitor.metrics.vm.write.MetricWriteContext;
import cc.fascinated.monitor.metrics.server.model.VmGaugeSeries;
import lombok.Getter;
import lombok.experimental.Accessors;
import org.jetbrains.annotations.Nullable;

/** Up/down gauge for a server, and the only status series alerts can target. */
@Getter
@Accessors(fluent = true)
public enum ServerStatusSeries implements VmGaugeSeries {
    UP("monitor_server_up",
            AlertInfo.of("Server status", AlertUnit.STATE, AlertOperator.LESS_THAN, 1)
                    .constrainedTo(new AlertInfo.Constraints(AlertOperator.LESS_THAN, 0.0, 1.0, false))
                    .asDefault(0, AlertSeverity.CRITICAL));

    private final String metricName;
    @Nullable
    private final AlertInfo alertInfo;

    ServerStatusSeries(String metricName, @Nullable AlertInfo alertInfo) {
        this.metricName = metricName;
        this.alertInfo = alertInfo;
    }

    /** Records the server as up. */
    public static void writeOnline(MetricWriteContext ctx) {
        UP.write(ctx, 1);
    }

    /** Records the server as down. */
    public static void writeOffline(MetricWriteContext ctx) {
        UP.write(ctx, 0);
    }
}
