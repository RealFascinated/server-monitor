package cc.fascinated.monitor.metrics.server.series;

import cc.fascinated.monitor.metrics.vm.write.MetricWriteContext;
import cc.fascinated.monitor.server.ingest.payload.AgentMetrics;
import cc.fascinated.monitor.metrics.server.model.ExtractedSeries;
import lombok.Getter;
import lombok.experimental.Accessors;

import java.util.function.Function;

/**
 * Agent process self-metrics. Stored per server but only served through the admin fleet metrics,
 * so they are deliberately not part of the per-server metric catalog.
 */
@Getter
@Accessors(fluent = true)
public enum AgentSeries implements ExtractedSeries<AgentMetrics> {
    RSS_BYTES("monitor_agent_rss_bytes", AgentMetrics::rssBytes),
    GOROUTINES("monitor_agent_goroutines", AgentMetrics::goroutines),
    HEAP_IN_USE_BYTES("monitor_agent_heap_in_use_bytes", AgentMetrics::heapInUseBytes),
    OPEN_FDS("monitor_agent_open_fds", AgentMetrics::openFds),
    UPTIME_SECONDS("monitor_agent_uptime_seconds", AgentMetrics::uptimeSeconds),
    LAST_PUSH_DURATION_MS("monitor_agent_last_push_duration_ms", AgentMetrics::lastPushDurationMs),
    LAST_PUSH_PAYLOAD_BYTES("monitor_agent_last_push_payload_bytes", AgentMetrics::lastPushPayloadBytes),
    PUSH_FAILURES_TOTAL("monitor_agent_push_failures_total", AgentMetrics::pushFailuresTotal),
    BUFFERED_SAMPLES("monitor_agent_buffered_samples", AgentMetrics::bufferedSamples),
    BUFFERED_BYTES("monitor_agent_buffered_bytes", AgentMetrics::bufferedBytes),
    BUFFER_OLDEST_AGE_SECONDS("monitor_agent_buffer_oldest_age_seconds", AgentMetrics::bufferOldestAgeSeconds),
    BUFFER_DROPPED_TOTAL("monitor_agent_buffer_dropped_total", AgentMetrics::bufferDroppedTotal);

    public static final String METRIC_NAME_PREFIX = "monitor_agent_";

    private final String metricName;
    private final Function<AgentMetrics, Number> extractor;

    AgentSeries(String metricName, Function<AgentMetrics, Number> extractor) {
        this.metricName = metricName;
        this.extractor = extractor;
    }

    /** Writes one agent self-report sample, skipping fields the agent left out. */
    public static void write(MetricWriteContext ctx, AgentMetrics agent) {
        ExtractedSeries.writeAll(ctx, values(), agent);
    }
}
