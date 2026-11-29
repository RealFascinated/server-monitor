package cc.fascinated.monitor.repository;

import cc.fascinated.monitor.model.domain.server.ServerStatus;
import cc.fascinated.monitor.model.persistance.ServerRow;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface ServerRepository extends JpaRepository<ServerRow, Long> {

    List<ServerRow> findByStatus(ServerStatus status);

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
