package cc.fascinated.monitor.server;

import cc.fascinated.monitor.server.domain.ServerRow;
import cc.fascinated.monitor.server.folder.ServerFolderRow;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.jetbrains.annotations.Nullable;

/** Request body for creating a server: its name and an optional folder to put it in. */
public record ServerCreateRequest(
        @NotBlank(message = "Name must not be empty")
        @Size(max = ServerRow.NAME_MAX_LENGTH,
                message = "Name must be at most " + ServerRow.NAME_MAX_LENGTH + " characters")
        String name,
        @Nullable
        @Size(max = ServerFolderRow.NAME_MAX_LENGTH,
                message = "Folder name must be at most " + ServerFolderRow.NAME_MAX_LENGTH + " characters")
        String folderName
) {}
