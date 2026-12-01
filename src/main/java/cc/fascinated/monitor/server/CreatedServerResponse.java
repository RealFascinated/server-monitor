package cc.fascinated.monitor.server;

import java.util.UUID;

/** Result of creating a server: its name and id plus the ingest token its agent must send. */
public record CreatedServerResponse(
        String serverName,
        Long serverId,
        UUID ingestToken
) {}
