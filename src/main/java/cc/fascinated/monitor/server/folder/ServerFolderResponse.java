package cc.fascinated.monitor.server.folder;

/** A folder as the UI shows it: its id, name and position. */
public record ServerFolderResponse(long id, String name, int position) {
    /** Builds the response from the stored folder. */
    public static ServerFolderResponse from(ServerFolderRow folder) {
        return new ServerFolderResponse(folder.getId(), folder.getName(), folder.getPosition());
    }
}
