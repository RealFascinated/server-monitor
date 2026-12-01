package cc.fascinated.monitor.preference;

import org.springframework.data.jpa.repository.JpaRepository;

/** JPA repository for global settings. */
public interface SettingRepository extends JpaRepository<SettingRow, String> { }
