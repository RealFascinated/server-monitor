package cc.fascinated.monitor.server.folder;

import cc.fascinated.monitor.server.support.ServerRequestConstraints;
import jakarta.validation.constraints.Size;
import org.jetbrains.annotations.Nullable;

/** Request body moving a server into a folder, blank or null to take it out of any. */
public record UpdateServerFolderRequest(
        @Nullable
        @Size(max = ServerRequestConstraints.FOLDER_NAME_MAX_LENGTH,
                message = "Folder name must be at most " + ServerRequestConstraints.FOLDER_NAME_MAX_LENGTH + " characters")
        String folderName
) {}
