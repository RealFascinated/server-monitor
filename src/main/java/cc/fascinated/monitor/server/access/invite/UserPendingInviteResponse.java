package cc.fascinated.monitor.server.access.invite;

import cc.fascinated.monitor.server.domain.ServerRow;
import cc.fascinated.monitor.user.UserRow;
import cc.fascinated.monitor.server.access.role.ServerRole;

import java.time.Instant;

/** An invite waiting for the user, as shown in their own invite list. */
public record UserPendingInviteResponse(
        long inviteId,
        long serverId,
        String serverName,
        ServerRole role,
        String invitedByEmail,
        Instant expiresAt,
        Instant createdAt
) {
    /** Builds the entry from the invite, its server and the inviter. */
    public static UserPendingInviteResponse from(
            ServerInviteRow invite,
            ServerRow server,
            UserRow invitedBy
    ) {
        return new UserPendingInviteResponse(
                invite.getId(),
                server.getId(),
                server.getServerName(),
                invite.getRole(),
                invitedBy.getEmail(),
                invite.getExpiresAt(),
                invite.getCreatedAt()
        );
    }
}
