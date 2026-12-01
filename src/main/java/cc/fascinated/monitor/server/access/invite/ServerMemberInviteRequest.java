package cc.fascinated.monitor.server.access.invite;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/** Request body inviting a user to a server by email. */
public record ServerMemberInviteRequest(
        @NotBlank(message = "Email must not be empty")
        @Email(message = "Email must be valid")
        String email
) {}
