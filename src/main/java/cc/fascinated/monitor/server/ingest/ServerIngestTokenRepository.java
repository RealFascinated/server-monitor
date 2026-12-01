package cc.fascinated.monitor.server.ingest;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/** JPA repository for the servers' ingest tokens. */
public interface ServerIngestTokenRepository extends JpaRepository<IngestTokenRow, Long> {
    /** The token row matching a presented hash. */
    Optional<IngestTokenRow> findByTokenHash(String tokenHash);

    /** The token row for a server. */
    Optional<IngestTokenRow> findByServerId(long serverId);
}
