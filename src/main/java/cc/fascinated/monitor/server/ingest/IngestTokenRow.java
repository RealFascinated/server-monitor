package cc.fascinated.monitor.server.ingest;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Persisted ingest token: the hash of the token and the server it belongs to. */
@Entity
@Table(name = "server_ingest_tokens")
@NoArgsConstructor
@Getter
@Setter
public class IngestTokenRow {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Setter(AccessLevel.NONE)
    private Long id;

    @Column(name = "token_hash", nullable = false, unique = true)
    private String tokenHash;

    @Column(name = "server_id", nullable = false, unique = true)
    @Setter(AccessLevel.NONE)
    private Long serverId;

    public IngestTokenRow(String tokenHash, Long serverId) {
        this.tokenHash = tokenHash;
        this.serverId = serverId;
    }
}
