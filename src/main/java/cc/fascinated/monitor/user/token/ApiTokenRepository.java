package cc.fascinated.monitor.user.token;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/** JPA repository for API tokens. */
public interface ApiTokenRepository extends JpaRepository<ApiTokenRow, Long> {
    /** The token with this hash, used when authenticating a request. */
    Optional<ApiTokenRow> findByTokenHash(String tokenHash);

    /** A token, provided it belongs to the user. */
    Optional<ApiTokenRow> findByIdAndUserId(long id, long userId);

    /** The user's unrevoked tokens, newest first. */
    List<ApiTokenRow> findByUserIdAndRevokedAtIsNullOrderByCreatedAtDesc(long userId);

    /** How many unrevoked tokens the user has, for the per-user limit. */
    long countByUserIdAndRevokedAtIsNull(long userId);

    /** Records a use without loading the row, so authenticating never contends on the entity. */
    @Transactional
    @Modifying
    @Query("update ApiTokenRow t set t.lastUsedAt = :at where t.id = :id")
    void touch(long id, Instant at);

    /** Removes tokens that expired or were revoked before {@code cutoff}. */
    @Modifying
    @Query("delete from ApiTokenRow t where (t.expiresAt is not null and t.expiresAt < :cutoff) "
            + "or (t.revokedAt is not null and t.revokedAt < :cutoff)")
    int deleteStale(Instant cutoff);
}
