package cc.fascinated.monitor.user;

import java.time.Instant;

/** The signed-in user as the API returns them. */
public record UserResponse(
        long id,
        String email,
        UserRole role,
        Instant createdAt
) {
    /** Builds the response from the stored user. */
    public static UserResponse from(UserRow user) {
        return new UserResponse(user.getId(), user.getEmail(), user.getRole(), user.getCreatedAt());
    }
}
