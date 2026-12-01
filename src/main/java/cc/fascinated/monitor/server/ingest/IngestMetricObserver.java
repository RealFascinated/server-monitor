package cc.fascinated.monitor.server.ingest;

import cc.fascinated.monitor.metrics.vm.write.MetricSink;
import org.jspecify.annotations.Nullable;

/** Lets other features watch the samples of a live ingest without the ingest service knowing about them. */
public interface IngestMetricObserver {
    /**
     * Returns a sink that receives every sample written for this server, or null when nothing needs to observe it.
     *
     * @param serverId         the server being ingested
     * @param timestampSeconds the epoch second the samples are written at
     */
    @Nullable
    MetricSink sinkFor(long serverId, long timestampSeconds);
}
