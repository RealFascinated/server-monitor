package cc.fascinated.monitor.server.access.invite;

import jakarta.validation.constraints.NotBlank;

/** Request body carrying the invite token to accept. */
public record ServerInviteAcceptRequest(
        @NotBlank(message = "Token must not be empty")
        String token
) {}
