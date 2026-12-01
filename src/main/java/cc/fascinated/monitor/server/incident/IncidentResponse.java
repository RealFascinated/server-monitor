package cc.fascinated.monitor.server.incident;

import org.jetbrains.annotations.Nullable;

import java.time.Instant;

/** An outage window for a server: when it started and, once back, when it ended. */
public record IncidentResponse(
        long id,
        long serverId,
        Instant startedAt,
        @Nullable Instant resolvedAt
) {
    /** Builds the response from the stored row. */
    public static IncidentResponse from(IncidentRow row) {
        return new IncidentResponse(
                row.getId(),
                row.getServerId(),
                row.getStartedAt(),
                row.getResolvedAt()
        );
    }
}
