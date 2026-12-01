package cc.fascinated.monitor.server.access;

/** A single thing a member may do on a server; each one is a bit in a role's mask. */
public enum ServerPermission {
    VIEW_SERVER,
    VIEW_METRICS,
    LIST_MEMBERS,
    LIST_INVITES,
    INVITE_MEMBERS,
    REMOVE_MEMBERS,
    REVOKE_INVITES,
    LEAVE_SERVER,
    RENAME_SERVER,
    DELETE_SERVER,
    ROTATE_INGEST_TOKEN,
    ASSIGN_FOLDER;

    /** This permission as its bit in a role's mask. */
    public int bit() {
        return 1 << ordinal();
    }
}
