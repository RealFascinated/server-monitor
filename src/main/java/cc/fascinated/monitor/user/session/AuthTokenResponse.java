package cc.fascinated.monitor.user.session;

import java.time.Instant;

/** Session token handed to a client after registering or logging in. */
public record AuthTokenResponse(
        String token,
        Instant expiresAt
) {}
