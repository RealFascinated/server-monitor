package cc.fascinated.monitor.server.access.invite;

import cc.fascinated.monitor.server.access.role.ServerRole;
import java.time.Instant;

/** A freshly created invite, including the raw token that is mailed out. */
public record ServerInviteCreatedResponse(
        long inviteId,
        String email,
        ServerRole role,
        Instant expiresAt,
        String token
) {
    /** Builds the response from the stored invite and the raw token. */
    public static ServerInviteCreatedResponse from(ServerInviteRow invite, String token) {
        return new ServerInviteCreatedResponse(
                invite.getId(),
                invite.getEmail(),
                invite.getRole(),
                invite.getExpiresAt(),
                token
        );
    }
}
