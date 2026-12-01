package cc.fascinated.monitor.server.incident;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/** JPA repository for server incidents. */
public interface IncidentRepository extends JpaRepository<IncidentRow, Long> {

    /** How many incidents the server has had, for pagination. */
    long countByServerId(long serverId);

    /** One page of a server's incidents, newest first. */
    List<IncidentRow> findByServerIdOrderByStartedAtDesc(long serverId, Pageable pageable);

    /** The server's still-open incident, if it has one. */
    Optional<IncidentRow> findByServerIdAndResolvedAtIsNull(long serverId);
}
