package cc.fascinated.monitor.server.folder;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Request body naming a folder, for creating or renaming one. */
public record FolderNameRequest(
        @NotBlank(message = "Name must not be empty")
        @Size(max = ServerFolderRow.NAME_MAX_LENGTH,
                message = "Folder name must be at most " + ServerFolderRow.NAME_MAX_LENGTH + " characters")
        String name
) {}
