package cc.fascinated.monitor.server.access.invite;

import cc.fascinated.monitor.server.access.role.ServerRole;
import java.time.Instant;

/** An outstanding invite as shown in a server's access list. */
public record PendingInviteResponse(
        long inviteId,
        String email,
        ServerRole role,
        Instant expiresAt,
        Instant createdAt
) {
    /** Builds the entry from the stored invite. */
    public static PendingInviteResponse from(ServerInviteRow invite) {
        return new PendingInviteResponse(
                invite.getId(),
                invite.getEmail(),
                invite.getRole(),
                invite.getExpiresAt(),
                invite.getCreatedAt()
        );
    }
}
