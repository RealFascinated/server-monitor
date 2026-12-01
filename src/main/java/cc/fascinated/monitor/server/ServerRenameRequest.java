package cc.fascinated.monitor.server;

import cc.fascinated.monitor.server.support.ServerRequestConstraints;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Request body for renaming a server. */
public record ServerRenameRequest(
        @NotBlank(message = "Name must not be empty")
        @Size(max = ServerRequestConstraints.SERVER_NAME_MAX_LENGTH,
                message = "Name must be at most " + ServerRequestConstraints.SERVER_NAME_MAX_LENGTH + " characters")
        String name
) {}
