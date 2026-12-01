package cc.fascinated.monitor.server.folder;

/**
 * The folder one server is filed under for a user, as the folder query projects it.
 *
 * @param serverId the server the assignment belongs to
 * @param name     the name of the folder it sits in
 */
public record ServerFolderNameRow(Long serverId, String name) {}
