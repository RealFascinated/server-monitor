package cc.fascinated.monitor.user.session;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/** JPA repository for user sessions. */
public interface UserSessionRepository extends JpaRepository<UserSessionRow, Long> {
    /** The session with this token hash, provided it has not expired. */
    Optional<UserSessionRow> findByTokenHashAndExpiresAtAfter(String tokenHash, Instant now);

    /** A session, provided it belongs to the user. */
    Optional<UserSessionRow> findByIdAndUserId(long id, long userId);

    /** The user's active sessions, newest first. */
    List<UserSessionRow> findByUserIdAndExpiresAtAfterOrderByCreatedAtDesc(long userId, Instant now);

    /** How many sessions have not yet expired. */
    long countByExpiresAtAfter(Instant now);

    /** Ends the session with this token hash. */
    void deleteByTokenHash(String tokenHash);

    /** Ends every session of the user. */
    void deleteByUserId(long userId);

    /** Ends every session of the user except the one with this hash. */
    void deleteByUserIdAndTokenHashNot(long userId, String tokenHash);

    /** Deletes sessions that expired at or before the cutoff. */
    long deleteByExpiresAtLessThanEqual(Instant expiresAt);
}
