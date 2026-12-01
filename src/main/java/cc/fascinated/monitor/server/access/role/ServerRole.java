package cc.fascinated.monitor.server.access.role;

import java.util.EnumSet;
import java.util.Set;

/** A membership role and the permissions it grants. */
public enum ServerRole {
    OWNER(false, EnumSet.complementOf(EnumSet.of(ServerPermission.LEAVE_SERVER))),
    VIEWER(true, EnumSet.of(
            ServerPermission.VIEW_SERVER,
            ServerPermission.VIEW_METRICS,
            ServerPermission.LEAVE_SERVER,
            ServerPermission.ASSIGN_FOLDER
    ));

    private final boolean removable;
    private final Set<ServerPermission> permissions;

    ServerRole(boolean removable, Set<ServerPermission> permissions) {
        this.removable = removable;
        this.permissions = permissions;
    }

    /** True when this role grants the permission. */
    public boolean has(ServerPermission permission) {
        return this.permissions.contains(permission);
    }

    /** Everything this role may do, in declaration order. */
    public Set<ServerPermission> permissions() {
        return this.permissions;
    }

    /** True when a member holding this role can be removed from a server by its owner. */
    public boolean isRemovable() {
        return this.removable;
    }
}
