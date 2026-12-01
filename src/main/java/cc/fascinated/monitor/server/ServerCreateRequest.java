package cc.fascinated.monitor.server;

import cc.fascinated.monitor.server.support.ServerRequestConstraints;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.jetbrains.annotations.Nullable;

/** Request body for creating a server: its name and an optional folder to put it in. */
public record ServerCreateRequest(
        @NotBlank(message = "Name must not be empty")
        @Size(max = ServerRequestConstraints.SERVER_NAME_MAX_LENGTH,
                message = "Name must be at most " + ServerRequestConstraints.SERVER_NAME_MAX_LENGTH + " characters")
        String name,
        @Nullable
        @Size(max = ServerRequestConstraints.FOLDER_NAME_MAX_LENGTH,
                message = "Folder name must be at most " + ServerRequestConstraints.FOLDER_NAME_MAX_LENGTH + " characters")
        String folderName
) {}
