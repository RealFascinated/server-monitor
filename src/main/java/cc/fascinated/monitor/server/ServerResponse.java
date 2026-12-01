package cc.fascinated.monitor.server;

import cc.fascinated.monitor.server.access.role.ServerPermission;
import cc.fascinated.monitor.server.access.role.ServerRole;
import cc.fascinated.monitor.server.domain.ServerCpuSnapshot;
import cc.fascinated.monitor.server.domain.ServerDiskSnapshot;
import cc.fascinated.monitor.server.domain.ServerInventoryResponse;
import cc.fascinated.monitor.server.domain.ServerMemorySnapshot;
import cc.fascinated.monitor.server.domain.ServerRow;
import cc.fascinated.monitor.server.domain.ServerStatus;
import org.jetbrains.annotations.Nullable;

import java.time.Instant;
import java.util.List;

/** A server as the UI sees it: its state, the caller's role and permissions, and its latest inventory. */
public record ServerResponse(
        long serverId,
        String serverName,
        ServerStatus status,
        Long uptimeSeconds,
        String agentVersion,
        Instant createdAt,
        Instant lastHeartbeat,
        Double uptimePercent30d,
        ServerRole role,
        List<ServerPermission> permissions,
        String folderName,
        ServerInventoryResponse inventory,
        @Nullable ServerCpuSnapshot cpu,
        @Nullable ServerMemorySnapshot memory,
        @Nullable ServerDiskSnapshot disk
) {
    /** Builds the response from the stored row, the caller's role and the latest inventory snapshots. */
    public static ServerResponse from(
            ServerRow server,
            ServerRole role,
            @Nullable ServerCpuSnapshot cpu,
            @Nullable ServerMemorySnapshot memory,
            @Nullable ServerDiskSnapshot disk,
            Double uptimePercent30d,
            String folderName
    ) {
        return new ServerResponse(
                server.getId(),
                server.getServerName(),
                server.getStatus(),
                server.getLastUptimeSeconds(),
                server.getAgentVersion(),
                server.getCreatedAt(),
                server.getLastHeartbeat(),
                uptimePercent30d,
                role,
                List.copyOf(role.permissions()),
                folderName,
                server.getInventory() != null
                        ? ServerInventoryResponse.from(server.getInventory())
                        : null,
                cpu,
                memory,
                disk
        );
    }
}
