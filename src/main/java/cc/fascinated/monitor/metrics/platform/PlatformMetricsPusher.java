package cc.fascinated.monitor.metrics.platform;

import cc.fascinated.monitor.metrics.platform.collector.PlatformMetricsCollector;
import cc.fascinated.monitor.metrics.platform.collector.PlatformMetricsRecorder;
import cc.fascinated.monitor.metrics.vm.VictoriaMetricsWriteClient;
import cc.fascinated.monitor.metrics.vm.write.PrometheusWriteContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;

/** Collects the platform's own metrics and pushes them to VictoriaMetrics in one batch. */
@Component
@Slf4j
public class PlatformMetricsPusher {
    private final List<PlatformMetricsCollector> collectors;
    private final PlatformMetricsRecorder platformMetricsRecorder;
    private final VictoriaMetricsWriteClient victoriaMetricsWriteClient;

    public PlatformMetricsPusher(List<PlatformMetricsCollector> collectors,
                                 PlatformMetricsRecorder platformMetricsRecorder,
                                 VictoriaMetricsWriteClient victoriaMetricsWriteClient) {
        this.collectors = collectors;
        this.platformMetricsRecorder = platformMetricsRecorder;
        this.victoriaMetricsWriteClient = victoriaMetricsWriteClient;
    }

    /** Builds one payload from every collector and flushes it, logging instead of throwing when the write fails. */
    public void push() {
        long epochSeconds = Instant.now().getEpochSecond();
        StringBuilder buffer = new StringBuilder();
        PrometheusWriteContext ctx = new PrometheusWriteContext(buffer, epochSeconds);
        for (PlatformMetricsCollector collector : this.collectors) {
            collector.write(ctx);
        }
        this.platformMetricsRecorder.writeCountersAndHistograms(ctx);
        if (buffer.isEmpty()) {
            return;
        }
        try {
            this.victoriaMetricsWriteClient.flush(buffer.toString());
        } catch (Exception ex) {
            log.warn("Failed to push platform metrics to VictoriaMetrics: {}", ex.getMessage());
        }
    }
}
