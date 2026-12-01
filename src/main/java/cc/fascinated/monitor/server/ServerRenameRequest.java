package cc.fascinated.monitor.server;

import cc.fascinated.monitor.server.domain.ServerRow;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Request body for renaming a server. */
public record ServerRenameRequest(
        @NotBlank(message = "Name must not be empty")
        @Size(max = ServerRow.NAME_MAX_LENGTH,
                message = "Name must be at most " + ServerRow.NAME_MAX_LENGTH + " characters")
        String name
) {}
