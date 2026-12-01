package cc.fascinated.monitor.server.event;

/**
 * Published inside the access transaction when a user gains access to a server.
 *
 * @param serverId the server the user joined
 * @param userId   the user who gained access
 */
public record ServerMemberAddedEvent(long serverId, long userId) {
}
