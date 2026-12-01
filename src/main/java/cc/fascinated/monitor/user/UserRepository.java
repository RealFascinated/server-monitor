package cc.fascinated.monitor.user;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/** JPA repository for user accounts. */
public interface UserRepository extends JpaRepository<UserRow, Long> {
    /** The account with this email address, ignoring case. */
    Optional<UserRow> findByEmailIgnoreCase(String email);

    /** True when an account already uses this email address. */
    boolean existsByEmailIgnoreCase(String email);
}
