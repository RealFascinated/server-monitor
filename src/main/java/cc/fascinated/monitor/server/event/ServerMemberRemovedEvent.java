package cc.fascinated.monitor.server.event;

/**
 * Published inside the access transaction when a user loses access to a server.
 *
 * @param serverId the server the user left
 * @param userId   the user who lost access
 */
public record ServerMemberRemovedEvent(long serverId, long userId) {
}
