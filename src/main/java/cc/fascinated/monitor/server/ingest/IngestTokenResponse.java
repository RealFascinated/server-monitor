package cc.fascinated.monitor.server.ingest;

import java.util.UUID;

/** A server's ingest token, returned when it is created or rotated. */
public record IngestTokenResponse(
        Long serverId,
        UUID ingestToken
) {}
