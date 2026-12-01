package cc.fascinated.monitor.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Login credentials. */
public record LoginRequest(
        @NotBlank @Email String email,
        @NotBlank @Size(max = 128) String password
) {}
