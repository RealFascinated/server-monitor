package cc.fascinated.monitor.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/** Request body asking for a password reset link. */
public record ForgotPasswordRequest(
        @NotBlank @Email String email
) {}
