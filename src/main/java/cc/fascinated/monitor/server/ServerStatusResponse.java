package cc.fascinated.monitor.server;

import cc.fascinated.monitor.server.domain.ServerRow;
import cc.fascinated.monitor.server.domain.ServerStatus;
import java.time.Instant;

/** Status summary of one server: state, last heartbeat, agent version and whether metrics exist. */
public record ServerStatusResponse(
        long serverId,
        ServerStatus status,
        Instant lastHeartbeat,
        String agentVersion,
        boolean hasMetrics
) {
    /** Builds the summary from the stored row. */
    public static ServerStatusResponse from(ServerRow server) {
        return new ServerStatusResponse(
                server.getId(),
                server.getStatus(),
                server.getLastHeartbeat(),
                server.getAgentVersion(),
                server.getLastUpdated() != null
        );
    }
}
