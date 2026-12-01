package cc.fascinated.monitor.server.domain;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/** Persisted server: its name, status, heartbeat bookkeeping and last known agent identity. */
@Entity
@Table(name = "servers")
@NoArgsConstructor
@Getter
@Setter
public class ServerRow {
    /** Longest server name the API accepts. */
    public static final int NAME_MAX_LENGTH = 64;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Setter(AccessLevel.NONE)
    private Long id;

    @Column(name = "server_name", nullable = false)
    private String serverName;

    @OneToOne(mappedBy = "server", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private ServerInventoryRow inventory;

    @Enumerated(EnumType.STRING)
    @Column(name = "status")
    private ServerStatus status;

    @Column(name = "last_updated")
    private Instant lastUpdated;

    @Column(name = "last_heartbeat")
    private Instant lastHeartbeat;

    @Column(name = "last_uptime_seconds")
    private Long lastUptimeSeconds;

    @Column(name = "agent_version")
    private String agentVersion;

    @Column(name = "created_at", nullable = false)
    @Setter(AccessLevel.NONE)
    private Instant createdAt;

    public ServerRow(String serverName, Instant createdAt) {
        this.serverName = serverName;
        this.createdAt = createdAt;
        this.status = ServerStatus.PENDING;
    }
}
