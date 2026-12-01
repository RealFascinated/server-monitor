package cc.fascinated.monitor.server.folder;

/** The folder a server was moved into, or none. */
public record ServerFolderAssignmentResponse(long serverId, String folderName) {}
