package cc.fascinated.monitor.alert.engine;

import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

/**
 * The in-memory alert state of every (rule, server, series), shared by the evaluator that updates it, the
 * rehydrator that restores it and the services that silence or purge it.
 */
@Component
public class AlertSeriesStates {
    private final ConcurrentHashMap<StateKey, TrackedSeries> states = new ConcurrentHashMap<>();

    /** Identifies one tracked series. */
    record StateKey(long ruleId, long serverId, String seriesKey) {}

    @Nullable
    TrackedSeries get(StateKey key) {
        return this.states.get(key);
    }

    TrackedSeries computeIfAbsent(StateKey key, Function<StateKey, TrackedSeries> factory) {
        return this.states.computeIfAbsent(key, factory);
    }

    void put(StateKey key, TrackedSeries tracked) {
        this.states.put(key, tracked);
    }

    /** Removes the key only while it still maps to {@code tracked}. */
    boolean remove(StateKey key, TrackedSeries tracked) {
        return this.states.remove(key, tracked);
    }

    Set<Map.Entry<StateKey, TrackedSeries>> entries() {
        return this.states.entrySet();
    }

    /** Drops all state for rules whose definition changed; their open events are closed by the caller. */
    public void purgeRules(Collection<Long> ruleIds) {
        if (ruleIds.isEmpty()) {
            return;
        }
        this.states.keySet().removeIf(key -> ruleIds.contains(key.ruleId()));
    }

    /** Drops the state of some rules on one server, e.g. when it leaves their group. */
    public void purgeServerRules(Collection<Long> ruleIds, long serverId) {
        if (ruleIds.isEmpty()) {
            return;
        }
        this.states.keySet().removeIf(key -> key.serverId() == serverId && ruleIds.contains(key.ruleId()));
    }

    /** Forgets all state; used by tests. */
    public void clear() {
        this.states.clear();
    }
}
