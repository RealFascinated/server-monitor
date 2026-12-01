package cc.fascinated.monitor.server.access;

import cc.fascinated.monitor.user.UserRow;

/** The owner of a server as the access list shows them. */
public record ServerAccessUserResponse(
        long id,
        String email
) {
    /** Builds the entry from a user row. */
    public static ServerAccessUserResponse from(UserRow user) {
        return new ServerAccessUserResponse(user.getId(), user.getEmail());
    }
}
