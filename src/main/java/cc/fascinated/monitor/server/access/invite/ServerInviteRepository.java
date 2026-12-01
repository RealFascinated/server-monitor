package cc.fascinated.monitor.server.access;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/** JPA repository for server invites. */
public interface ServerInviteRepository extends JpaRepository<ServerInviteRow, Long> {
    /** True when the address already has an invite to the server. */
    boolean existsByServerIdAndEmailIgnoreCase(long serverId, String email);

    /** Every invite for one server, expired or not. */
    List<ServerInviteRow> findByServerId(long serverId);

    /** Invites for an email address that have not yet expired. */
    List<ServerInviteRow> findByEmailIgnoreCaseAndExpiresAtAfter(String email, Instant now);

    /** The invite with this token hash, provided it has not expired. */
    Optional<ServerInviteRow> findByTokenHashAndExpiresAtAfter(String tokenHash, Instant now);
}
