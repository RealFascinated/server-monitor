package cc.fascinated.monitor.server.access.invite;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/** JPA repository for server invites. */
public interface ServerInviteRepository extends JpaRepository<ServerInviteRow, Long> {
    /** True when the address already has an invite to the server. */
    boolean existsByServerIdAndEmailIgnoreCase(long serverId, String email);

    /** Deletes the address's expired invite to the server so a fresh one can be issued; runs immediately. */
    @Modifying
    @Query("delete from ServerInviteRow invite where invite.serverId = :serverId and lower(invite.email) = lower(:email) and invite.expiresAt <= :now")
    int deleteExpired(long serverId, String email, Instant now);

    /** Every invite for one server, expired or not. */
    List<ServerInviteRow> findByServerId(long serverId);

    /** Invites for an email address that have not yet expired. */
    List<ServerInviteRow> findByEmailIgnoreCaseAndExpiresAtAfter(String email, Instant now);

    /** The invite with this token hash, provided it has not expired. */
    Optional<ServerInviteRow> findByTokenHashAndExpiresAtAfter(String tokenHash, Instant now);
}
