package cc.fascinated.monitor.user.token;

import lombok.Getter;
import lombok.experimental.Accessors;

import java.util.Arrays;
import java.util.Optional;
import java.util.Set;

/** What an API token may do. A scope listed in {@link #implies()} is granted along with the scope that lists it. */
@Getter
@Accessors(fluent = true)
public enum ApiTokenScope {
    SERVERS_READ("servers:read", "List servers with their status, hardware, current usage and outages"),
    METRICS_READ("metrics:read", "Browse the metric catalog and query metric history"),
    ALERTS_READ("alerts:read", "Read alert rules, groups, destinations and history, and preview rules against metric history"),
    ALERTS_WRITE("alerts:write", "Create, change, delete and silence alert rules, change which servers a group covers and send test notifications. Includes alerts:read", ALERTS_READ);

    private final String id;
    private final String description;
    private final Set<ApiTokenScope> implies;

    ApiTokenScope(String id, String description, ApiTokenScope... implies) {
        this.id = id;
        this.description = description;
        this.implies = Set.of(implies);
    }

    /** The scope with this id, empty when it is unknown. */
    public static Optional<ApiTokenScope> fromId(String id) {
        return Arrays.stream(values()).filter(scope -> scope.id.equals(id)).findFirst();
    }

    /** Whether holding {@code granted} lets the caller use something that requires this scope. */
    public boolean isGrantedBy(Set<ApiTokenScope> granted) {
        return granted.contains(this) || granted.stream().anyMatch(scope -> scope.implies.contains(this));
    }
}
