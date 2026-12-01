package cc.fascinated.monitor.alert.engine;

import cc.fascinated.monitor.alert.engine.RuleSnapshot;
import java.util.Map;

/** The rules that apply to one server, indexed by metric name, with how its notifications name and link it. */
public record ServerRules(long serverId, String serverName, String serverUrl, long loadedAtMillis, Map<String, RuleSnapshot[]> byMetric) {

    public boolean isEmpty() {
        return this.byMetric.isEmpty();
    }
}
