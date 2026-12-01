package cc.fascinated.monitor.server.access.member;

import cc.fascinated.monitor.server.domain.ServerRow;
import cc.fascinated.monitor.server.access.role.ServerRole;

import java.time.Instant;

/** A server the user has just joined, with the role they hold there. */
public record ServerMemberResponse(
        long serverId,
        String serverName,
        ServerRole role,
        Instant joinedAt
) {
    /** Builds the response from the server and membership rows. */
    public static ServerMemberResponse from(ServerRow server, ServerMemberRow member) {
        return new ServerMemberResponse(
                server.getId(),
                server.getServerName(),
                member.getRole(),
                member.getCreatedAt()
        );
    }
}
