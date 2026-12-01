package cc.fascinated.monitor.auth;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.Optional;

/** JPA repository for password reset tokens. */
public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetTokenRow, Long> {
    /** The reset token matching a presented hash, if it has not expired. */
    Optional<PasswordResetTokenRow> findByTokenHashAndExpiresAtAfter(String tokenHash, Instant now);

    /** Drops the user's outstanding reset tokens. */
    void deleteByUserId(long userId);
}
