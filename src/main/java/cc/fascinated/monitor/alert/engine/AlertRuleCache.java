package cc.fascinated.monitor.alert.engine;

import cc.fascinated.monitor.alert.group.AlertGroupRepository;
import cc.fascinated.monitor.alert.group.AlertGroupRow;
import cc.fascinated.monitor.alert.rule.AlertRuleRepository;
import cc.fascinated.monitor.alert.rule.AlertRuleRow;
import cc.fascinated.monitor.alert.model.MonitorAlertProperties;
import cc.fascinated.monitor.user.preference.TemperatureUnit;
import cc.fascinated.monitor.server.domain.ServerRepository;
import cc.fascinated.monitor.server.domain.ServerRow;
import cc.fascinated.monitor.config.MonitorProperties;
import cc.fascinated.monitor.user.preference.UserPreferencesService;
import cc.fascinated.monitor.alert.engine.RuleSnapshot;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * Per-server rule snapshots (the rules of every group the server is in) so the ingest path never queries the database. Empty snapshots are cached too,
 * which makes a server with no alerts cost one map lookup per ingest.
 */
@Component
public class AlertRuleCache {
    private final AlertRuleRepository ruleRepository;
    private final ServerRepository serverRepository;
    private final AlertGroupRepository groupRepository;
    private final MonitorAlertProperties properties;
    private final UserPreferencesService preferencesService;
    private final MonitorProperties monitorProperties;
    private final ConcurrentHashMap<Long, ServerRules> cache = new ConcurrentHashMap<>();

    public AlertRuleCache(AlertRuleRepository ruleRepository, ServerRepository serverRepository,
                          AlertGroupRepository groupRepository, MonitorAlertProperties properties,
                          UserPreferencesService preferencesService, MonitorProperties monitorProperties) {
        this.preferencesService = preferencesService;
        this.monitorProperties = monitorProperties;
        this.groupRepository = groupRepository;
        this.ruleRepository = ruleRepository;
        this.serverRepository = serverRepository;
        this.properties = properties;
    }

    /**
     * Applicable rules and their destinations for a server, reloaded once the cached snapshot is older than the TTL.
     */
    public ServerRules get(long serverId) {
        ServerRules cached = this.cache.get(serverId);
        if (cached != null && System.currentTimeMillis() - cached.loadedAtMillis() < this.properties.getCacheTtl().toMillis()) {
            return cached;
        }
        ServerRules loaded = load(serverId);
        this.cache.put(serverId, loaded);
        return loaded;
    }

    /** Drops the cached snapshot for a server after its rules or membership changed. */
    public void invalidate(long serverId) {
        this.cache.remove(serverId);
    }

    /** Drops every cached snapshot. */
    public void invalidateAll() {
        this.cache.clear();
    }

    private ServerRules load(long serverId) {
        List<AlertRuleRow> rows = this.ruleRepository.findApplicableToServer(serverId);
        long now = System.currentTimeMillis();
        if (rows.isEmpty()) {
            return new ServerRules(serverId, "", "", now, Map.of());
        }
        String serverName = this.serverRepository.findById(serverId).map(ServerRow::getServerName).orElse("Server " + serverId);
        Map<Long, Set<Long>> destinations = new HashMap<>();
        for (AlertGroupRow group : this.groupRepository.findAllWithDestinationsByIds(rows.stream().map(AlertRuleRow::getGroupId).collect(Collectors.toSet()))) {
            destinations.put(group.getId(), Set.copyOf(group.getDestinationIds()));
        }
        Map<Long, TemperatureUnit> temperatureUnits = new HashMap<>();
        Map<String, List<RuleSnapshot>> grouped = new HashMap<>();
        for (AlertRuleRow row : rows) {
            if (row.isEnabled()) {
                TemperatureUnit temperatureUnit = temperatureUnits.computeIfAbsent(row.getUserId(),
                        this.preferencesService::temperatureUnit);
                grouped.computeIfAbsent(row.getMetric(), ignored -> new ArrayList<>())
                        .add(RuleSnapshot.from(row, destinations.getOrDefault(row.getGroupId(), Set.of()), temperatureUnit));
            }
        }
        Map<String, RuleSnapshot[]> byMetric = new HashMap<>(grouped.size());
        grouped.forEach((metric, rules) -> byMetric.put(metric, rules.toArray(RuleSnapshot[]::new)));
        return new ServerRules(serverId, serverName, serverUrl(serverId), now, Map.copyOf(byMetric));
    }

    private String serverUrl(long serverId) {
        return this.monitorProperties.getWebsiteUrl().replaceAll("/+$", "") + "/servers/" + serverId;
    }
}
