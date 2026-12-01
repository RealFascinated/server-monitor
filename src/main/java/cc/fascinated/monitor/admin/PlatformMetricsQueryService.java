package cc.fascinated.monitor.admin;

import cc.fascinated.monitor.server.domain.ServerStatus;
import cc.fascinated.monitor.user.UserRepository;
import cc.fascinated.monitor.user.session.UserSessionRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Database queries behind the platform's fleet metrics. */
@Service
public class PlatformMetricsQueryService {
    private final UserRepository userRepository;
    private final UserSessionRepository userSessionRepository;
    private final JdbcTemplate jdbcTemplate;

    public PlatformMetricsQueryService(UserRepository userRepository, UserSessionRepository userSessionRepository,
                                       JdbcTemplate jdbcTemplate) {
        this.userRepository = userRepository;
        this.userSessionRepository = userSessionRepository;
        this.jdbcTemplate = jdbcTemplate;
    }

    /** Number of registered users. */
    public long countUsers() {
        return this.userRepository.count();
    }

    /** Users created in the last 24 hours. */
    public long countNewUsers24h() {
        return queryLong("SELECT COUNT(*) FROM users WHERE created_at > NOW() - INTERVAL '24 hours'");
    }

    /** Servers created in the last 24 hours. */
    public long countNewServers24h() {
        return queryLong("SELECT COUNT(*) FROM servers WHERE created_at > NOW() - INTERVAL '24 hours'");
    }

    /** Sessions that have not yet expired. */
    public long countActiveSessions() {
        return this.userSessionRepository.countByExpiresAtAfter(Instant.now());
    }

    /**
     * Counts servers per status. Rows whose status is null or not one of the known enum names are ignored.
     */
    public ServerStatusCounts serverStatusCounts() {
        List<Map<String, Object>> rows = this.jdbcTemplate.queryForList("""
                SELECT status, COUNT(*)::bigint AS cnt
                FROM servers
                GROUP BY status
                """);
        Map<ServerStatus, Long> countsByStatus = new EnumMap<>(ServerStatus.class);
        for (Map<String, Object> row : rows) {
            if (!(row.get("status") instanceof String statusName)) {
                continue;
            }
            ServerStatus status;
            try {
                status = ServerStatus.valueOf(statusName);
            } catch (IllegalArgumentException ex) {
                continue;
            }
            countsByStatus.put(status, ((Number) row.get("cnt")).longValue());
        }
        long online = countsByStatus.getOrDefault(ServerStatus.ONLINE, 0L);
        long offline = countsByStatus.getOrDefault(ServerStatus.OFFLINE, 0L);
        long pending = countsByStatus.getOrDefault(ServerStatus.PENDING, 0L);
        return new ServerStatusCounts(online + offline + pending, online, offline, pending);
    }

    /** Online servers counted per agent version, with unset versions grouped as unknown. */
    public Map<String, Long> serversByAgentVersion() {
        List<Map<String, Object>> rows = this.jdbcTemplate.queryForList("""
                SELECT COALESCE(NULLIF(agent_version, ''), 'unknown') AS label, COUNT(*)::bigint AS cnt
                FROM servers
                WHERE status = ?
                GROUP BY agent_version
                """, ServerStatus.ONLINE.name());
        return toLabelMap(rows);
    }

    /** Online servers counted per operating system, with unset values grouped as unknown. */
    public Map<String, Long> serversByOs() {
        List<Map<String, Object>> rows = this.jdbcTemplate.queryForList("""
                SELECT COALESCE(NULLIF(si.os_name, ''), 'unknown') AS label, COUNT(*)::bigint AS cnt
                FROM servers s
                LEFT JOIN server_inventory si ON si.server_id = s.id
                WHERE s.status = ?
                GROUP BY si.os_name
                """, ServerStatus.ONLINE.name());
        return toLabelMap(rows);
    }

    /** Size of the API's own Postgres database. */
    public long databaseSizeBytes() {
        return queryLong("SELECT pg_database_size(current_database())");
    }

    private long queryLong(String sql, Object... args) {
        Long value = this.jdbcTemplate.queryForObject(sql, Long.class, args);
        return value != null ? value : 0L;
    }

    private static Map<String, Long> toLabelMap(List<Map<String, Object>> rows) {
        Map<String, Long> result = new HashMap<>();
        for (Map<String, Object> row : rows) {
            result.put(String.valueOf(row.get("label")), ((Number) row.get("cnt")).longValue());
        }
        return result;
    }

    /** Fleet totals broken down by server status. */
    public record ServerStatusCounts(long total, long online, long offline, long pending) {}
}
