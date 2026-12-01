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
import cc.fascinated.monitor.server.ingest.payload.DockerContainerMetric;
import lombok.Getter;
import lombok.experimental.Accessors;
import org.jetbrains.annotations.Nullable;

import java.util.function.Function;

/** Resource usage of each Docker container running on a host. */
@Getter
@Accessors(fluent = true)
public enum DockerSeries implements VmMetricFamily, ExtractedSeries<DockerContainerMetric> {
    CPU_USAGE("monitor_container_cpu_usage",
            AlertInfo.of("Container CPU usage", AlertUnit.PERCENT, AlertOperator.MORE_THAN, 90), (DockerContainerMetric container) -> container.cpuUsage() == null ? null : container.cpuUsage().doubleValue()),
    MEMORY_USAGE("monitor_container_memory_usage",
            AlertInfo.of("Container memory usage", AlertUnit.BYTES, AlertOperator.MORE_THAN, 1073741824), DockerContainerMetric::memoryUsage),
    NETWORK_RX_BYTES_PER_SECOND("monitor_container_network_rx_bytes_per_second", DockerContainerMetric::networkRxBytesPerSecond),
    NETWORK_TX_BYTES_PER_SECOND("monitor_container_network_tx_bytes_per_second", DockerContainerMetric::networkTxBytesPerSecond),
    BLOCK_READ_BYTES_PER_SECOND("monitor_container_block_read_bytes_per_second", DockerContainerMetric::blockReadBytesPerSecond),
    BLOCK_WRITE_BYTES_PER_SECOND("monitor_container_block_write_bytes_per_second", DockerContainerMetric::blockWriteBytesPerSecond);

    private final VmMetricDescriptor descriptor;
    private final Function<DockerContainerMetric, Number> extractor;

    DockerSeries(String metricName, Function<DockerContainerMetric, Number> extractor) {
        this(metricName, null, extractor);
    }

    DockerSeries(String metricName, @Nullable AlertInfo alertInfo, Function<DockerContainerMetric, Number> extractor) {
        this.extractor = extractor;
        this.descriptor = new VmMetricDescriptor(metricName, alertInfo, MetricFamily.DOCKER, "monitor_container_");
    }

    /** Writes one container's CPU, memory, network and block I/O gauges under its container label. */
    public static void write(MetricWriteContext ctx, DockerContainerMetric container) {
        MetricWriteContext labeled = ctx.withLabel("container", container.containerName());
        ExtractedSeries.writeAll(labeled, values(), container);
    }
}
