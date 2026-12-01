package cc.fascinated.monitor.agent;

import java.util.List;

/** An available agent update: its version and its binaries. */
public record AgentUpdateResponse(
        String version,
        List<AgentUpdateAssetResponse> assets
) {}
