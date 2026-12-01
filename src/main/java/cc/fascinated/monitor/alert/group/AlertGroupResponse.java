package cc.fascinated.monitor.alert.group;

import java.time.Instant;
import java.util.List;

/** A rule group as the UI shows it, with its destinations, servers and alert counts. */
public record AlertGroupResponse(
        long id,
        String name,
        boolean autoAddServers,
        boolean enabled,
        boolean defaultGroup,
        List<GroupDestination> destinations,
        List<GroupServer> servers,
        long ruleCount,
        long firingCount,
        Instant createdAt
) {

    /** A server listed inside a group's response. */
    public record GroupServer(long id, String name) {}

    /** A destination listed inside a group's response. */
    public record GroupDestination(long id, String name) {}

    /** Builds the response from the stored group and its resolved members and counts. */
    public static AlertGroupResponse from(AlertGroupRow row, List<GroupDestination> destinations, List<GroupServer> servers,
                                          long ruleCount, long firingCount) {
        return new AlertGroupResponse(row.getId(), row.getName(), row.isAutoAddServers(), row.isEnabled(),
                row.isDefaultGroup(), destinations, servers, ruleCount, firingCount,
                row.getCreatedAt());
    }
}
