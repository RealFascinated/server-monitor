package cc.fascinated.monitor.server.event;

/**
 * Published, after the surrounding transaction commits, when a server's reachability flips.
 *
 * @param serverId the server whose status changed
 * @param up       true when it came online, false when it went offline
 */
public record ServerStatusChangedEvent(long serverId, boolean up) {
}
