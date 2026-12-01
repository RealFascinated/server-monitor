package cc.fascinated.monitor.user.session;

import java.time.Instant;

/** One signed-in device: when it signed in, when it expires, and readable device and location labels. */
public record UserSessionResponse(
        long id,
        Instant createdAt,
        Instant expiresAt,
        boolean current,
        String deviceLabel,
        String locationLabel
) {
}
