package cc.fascinated.monitor.server.access;

/** A membership role and the permissions it grants. */
public enum ServerRole {
    OWNER(ServerPermissions.ALL & ~ServerPermission.LEAVE_SERVER.bit()),
    VIEWER(
            ServerPermission.VIEW_SERVER,
            ServerPermission.VIEW_METRICS,
            ServerPermission.LEAVE_SERVER,
            ServerPermission.ASSIGN_FOLDER
    );

    private final int permissionMask;

    ServerRole(int permissionMask) {
        this.permissionMask = permissionMask;
    }

    ServerRole(ServerPermission... permissions) {
        this.permissionMask = ServerPermissions.maskOf(permissions);
    }

    /** True when this role grants the permission. */
    public boolean has(ServerPermission permission) {
        return (permissionMask & permission.bit()) != 0;
    }

    /** Bit mask of everything this role may do. */
    public int permissionMask() {
        return permissionMask;
    }
}
