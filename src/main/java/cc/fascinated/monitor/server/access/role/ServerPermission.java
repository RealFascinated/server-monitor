package cc.fascinated.monitor.server.access.role;

/** A single thing a member may do on a server; listed by name in a server response. */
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
    ASSIGN_FOLDER
}
