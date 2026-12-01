package cc.fascinated.monitor.preference;

import org.springframework.data.jpa.repository.JpaRepository;

/** JPA repository for user preferences. */
public interface UserPreferenceRepository extends JpaRepository<UserPreferenceRow, UserPreferenceRow.Id> {
}
