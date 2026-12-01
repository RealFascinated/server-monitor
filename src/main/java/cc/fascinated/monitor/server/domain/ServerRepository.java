package cc.fascinated.monitor.server.domain;

import cc.fascinated.monitor.common.exception.impl.NotFoundException;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

/** JPA repository for servers, with the queries the stale-server sweep needs. */
public interface ServerRepository extends JpaRepository<ServerRow, Long> {

    /** The stored status of one server, empty when it does not exist; a cheap indexed read. */
    @Query("SELECT s.status FROM ServerRow s WHERE s.id = :id")
    java.util.Optional<ServerStatus> findStatusById(@Param("id") long id);

    /** Servers currently in the given state, used by the offline sweep. */
    List<ServerRow> findByStatus(ServerStatus status);

    /**
     * Loads a server or fails the request with a 404.
     *
     * @throws NotFoundException when no server has that id
     */
    default ServerRow findByIdOrThrow(long id) {
        return findById(id).orElseThrow(() -> new NotFoundException("Server \"%s\" not found".formatted(id)));
    }

    /** Servers still marked online whose last heartbeat is at or before the cutoff. */
    @Query("""
            SELECT s FROM ServerRow s
            WHERE (s.status IS NULL OR s.status = :onlineStatus)
            AND s.lastHeartbeat IS NOT NULL
            AND s.lastHeartbeat <= :cutoff
            """)
    List<ServerRow> findStaleServers(
            @Param("cutoff") Instant cutoff,
            @Param("onlineStatus") ServerStatus onlineStatus
    );

    /**
     * Flips one stale server to offline, but only if it is still stale at write time. Callers use the
     * returned count to decide whether they are the ones that actually flipped it, so an incident is opened
     * for that server exactly once even when a heartbeat lands between the stale lookup and this update.
     *
     * @return 1 when the server was updated, 0 when it was already offline, online or checked in again
     */
    @Modifying(clearAutomatically = true)
    @Query("""
            UPDATE ServerRow s
            SET s.status = :offlineStatus
            WHERE s.id = :id
            AND (s.status IS NULL OR s.status = :onlineStatus)
            AND s.lastHeartbeat IS NOT NULL
            AND s.lastHeartbeat <= :cutoff
            """)
    int markServerOfflineIfStale(
            @Param("id") long id,
            @Param("cutoff") Instant cutoff,
            @Param("offlineStatus") ServerStatus offlineStatus,
            @Param("onlineStatus") ServerStatus onlineStatus
    );
}
