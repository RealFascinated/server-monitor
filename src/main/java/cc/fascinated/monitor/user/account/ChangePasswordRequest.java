package cc.fascinated.monitor.user.account;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Request body changing the signed-in user's password. */
public record ChangePasswordRequest(
        @NotBlank @Size(max = 128) String currentPassword,
        @NotBlank @Size(min = 8, max = 128) String newPassword
) {}
