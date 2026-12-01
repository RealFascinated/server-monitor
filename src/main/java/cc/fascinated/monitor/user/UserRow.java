package cc.fascinated.monitor.user;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/** Persisted user account: email, password hash and role. */
@Entity
@Table(name = "users")
@NoArgsConstructor
@Getter
public class UserRow {
    /** Canonical form of an email address, trimmed and lowercased. */
    public static String normalizeEmail(String email) {
        return email.trim().toLowerCase();
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Setter(AccessLevel.NONE)
    private Long id;

    @Column(nullable = false, unique = true)
    private String email;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private UserRole role;

    @Column(name = "password_hash", nullable = false)
    @Setter
    private String passwordHash;

    @Column(name = "created_at", nullable = false)
    @Setter(AccessLevel.NONE)
    private Instant createdAt;

    public UserRow(String email, UserRole role, String passwordHash, Instant createdAt) {
        this.email = email;
        this.role = role;
        this.passwordHash = passwordHash;
        this.createdAt = createdAt;
    }
}
