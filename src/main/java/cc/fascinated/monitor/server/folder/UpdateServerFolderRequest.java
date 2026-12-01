package cc.fascinated.monitor.server.folder;

import jakarta.validation.constraints.Size;
import org.jetbrains.annotations.Nullable;

/** Request body moving a server into a folder, blank or null to take it out of any. */
public record UpdateServerFolderRequest(
        @Nullable
        @Size(max = ServerFolderRow.NAME_MAX_LENGTH,
                message = "Folder name must be at most " + ServerFolderRow.NAME_MAX_LENGTH + " characters")
        String folderName
) {}
