package cc.fascinated.monitor.agent;

/** One downloadable agent binary: its name, URL and checksum. */
public record AgentUpdateAssetResponse(
        String name,
        String downloadUrl,
        String checksum
) {}
