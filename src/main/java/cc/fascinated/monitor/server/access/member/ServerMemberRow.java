package cc.fascinated.monitor.server.access.member;

import cc.fascinated.monitor.server.access.role.ServerRole;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/** Persisted membership: which user holds which role on which server, and since when. */
@Entity
@Table(name = "server_members")
@IdClass(ServerMemberId.class)
@NoArgsConstructor
@Getter
@Setter
public class ServerMemberRow {
    @Id
    @Column(name = "server_id", nullable = false)
    private Long serverId;

    @Id
    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ServerRole role;

    @Column(name = "created_at", nullable = false)
    @Setter(AccessLevel.NONE)
    private Instant createdAt;

    public ServerMemberRow(Long serverId, Long userId, ServerRole role, Instant createdAt) {
        this.serverId = serverId;
        this.userId = userId;
        this.role = role;
        this.createdAt = createdAt;
    }
}
