package cc.fascinated.monitor.user.token;

import org.jetbrains.annotations.Nullable;

import java.time.Instant;
import java.util.List;

/** An API token as the UI lists it, without the secret. */
public record ApiTokenResponse(
        long id,
        String name,
        String prefix,
        List<String> scopes,
        Instant createdAt,
        @Nullable Instant expiresAt,
        @Nullable Instant lastUsedAt
) {

    /** Builds the response from the stored token and its parsed scopes. */
    public static ApiTokenResponse from(ApiTokenRow row, List<ApiTokenScope> scopes) {
        return new ApiTokenResponse(row.getId(), row.getName(), row.getTokenPrefix(),
                scopes.stream().map(ApiTokenScope::id).toList(), row.getCreatedAt(), row.getExpiresAt(),
                row.getLastUsedAt());
    }
}
