package cc.fascinated.monitor.server.folder;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Persisted server folder: its name, owner and position in that owner's list. */
@Entity
@Table(name = "server_folders")
@NoArgsConstructor
@Getter
@Setter
public class ServerFolderRow {
    /** Longest folder name the API accepts. */
    public static final int NAME_MAX_LENGTH = 20;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Setter(AccessLevel.NONE)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(nullable = false)
    private int position;

    public ServerFolderRow(String name, long userId, int position) {
        this.name = name;
        this.userId = userId;
        this.position = position;
    }
}
