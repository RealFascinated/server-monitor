package cc.fascinated.monitor.server.access.member;

import cc.fascinated.monitor.user.UserRow;
import cc.fascinated.monitor.server.access.role.ServerRole;

import java.time.Instant;

/** One non-owner member of a server in its access list. */
public record ServerMemberEntryResponse(
        long userId,
        String email,
        ServerRole role,
        Instant joinedAt
) {
    /** Builds the entry from the membership and the user row. */
    public static ServerMemberEntryResponse from(ServerMemberRow member, UserRow user) {
        return new ServerMemberEntryResponse(user.getId(), user.getEmail(), member.getRole(), member.getCreatedAt());
    }
}
