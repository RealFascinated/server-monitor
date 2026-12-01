package cc.fascinated.monitor.server.folder;

import cc.fascinated.monitor.auth.AuthenticatedUser;
import cc.fascinated.monitor.user.UserRow;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Endpoints for the user's server folders: listing, creating, reordering, renaming and deleting. */
@RestController
@RequestMapping(value = "/v1/user/server-folders")
public class ServerFolderController {
    private final ServerFolderService serverFolderService;

    public ServerFolderController(ServerFolderService serverFolderService) {
        this.serverFolderService = serverFolderService;
    }

    /** The user's folders in display order. */
    @GetMapping
    public List<ServerFolderResponse> listFolders(@AuthenticatedUser UserRow user) {
        return this.serverFolderService.listFolders(user);
    }

    /** Creates a folder at the end of the user's list. */
    @PostMapping
    public ServerFolderResponse createFolder(
            @AuthenticatedUser UserRow user,
            @Valid @RequestBody FolderNameRequest request
    ) {
        return this.serverFolderService.createFolder(user, request);
    }

    /** Stores a new ordering for the user's folders. */
    @PostMapping(value = "/reorder")
    public List<ServerFolderResponse> reorderFolders(
            @AuthenticatedUser UserRow user,
            @Valid @RequestBody ReorderServerFoldersRequest request
    ) {
        return this.serverFolderService.reorderFolders(user, request);
    }

    /** Renames one of the user's folders. */
    @PostMapping(value = "/{folderId}/rename")
    public ServerFolderResponse renameFolder(
            @AuthenticatedUser UserRow user,
            @PathVariable long folderId,
            @Valid @RequestBody FolderNameRequest request
    ) {
        return this.serverFolderService.renameFolder(user, folderId, request);
    }

    /** Deletes a folder; servers in it simply become ungrouped. */
    @DeleteMapping(value = "/{folderId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteFolder(@AuthenticatedUser UserRow user, @PathVariable long folderId) {
        this.serverFolderService.deleteFolder(user, folderId);
    }
}
