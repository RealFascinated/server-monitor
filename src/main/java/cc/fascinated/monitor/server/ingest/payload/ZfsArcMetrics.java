package cc.fascinated.monitor.server.ingest.payload;

/** ZFS ARC cache statistics from the agent. */
public record ZfsArcMetrics(
        long arcSizeBytes,
        long arcTargetBytes,
        long arcMaxBytes,
        long arcMinBytes,
        long arcDataBytes,
        long arcMetadataBytes,
        long l2arcSizeBytes,
        double arcHitRatio,
        long arcMissesPerSecond
) {}
