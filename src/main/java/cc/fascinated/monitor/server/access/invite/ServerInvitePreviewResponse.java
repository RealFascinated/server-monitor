package cc.fascinated.monitor.server.access.invite;

import cc.fascinated.monitor.server.domain.ServerRow;
import cc.fascinated.monitor.user.UserRow;
import cc.fascinated.monitor.server.access.role.ServerRole;

import java.time.Instant;

/** What an invite link shows before it is accepted: the server, the role and the inviter. */
public record ServerInvitePreviewResponse(
        String serverName,
        ServerRole role,
        String email,
        String invitedByEmail,
        Instant expiresAt
) {
    /** Builds the preview from the invite, its server and the inviter. */
    public static ServerInvitePreviewResponse from(
            ServerInviteRow invite,
            ServerRow server,
            UserRow invitedBy
    ) {
        return new ServerInvitePreviewResponse(
                server.getServerName(),
                invite.getRole(),
                invite.getEmail(),
                invitedBy.getEmail(),
                invite.getExpiresAt()
        );
    }
}
