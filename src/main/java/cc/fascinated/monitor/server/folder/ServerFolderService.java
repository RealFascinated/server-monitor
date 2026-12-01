package cc.fascinated.monitor.server.folder;

import cc.fascinated.monitor.common.exception.impl.BadRequestException;
import cc.fascinated.monitor.common.exception.impl.ConflictException;
import cc.fascinated.monitor.common.exception.impl.NotFoundException;
import cc.fascinated.monitor.server.domain.ServerRow;
import cc.fascinated.monitor.user.UserRow;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** CRUD and ordering for users' server folders, and moving a server between them. */
@Service
public class ServerFolderService {
    private final ServerFolderRepository serverFolderRepository;
    private final ServerFolderAssignmentRepository serverFolderAssignmentRepository;

    public ServerFolderService(ServerFolderRepository serverFolderRepository,
                               ServerFolderAssignmentRepository serverFolderAssignmentRepository) {
        this.serverFolderRepository = serverFolderRepository;
        this.serverFolderAssignmentRepository = serverFolderAssignmentRepository;
    }

    /** The user's folders in display order. */
    public List<ServerFolderResponse> listFolders(UserRow user) {
        return this.serverFolderRepository.findByUserIdOrderByPositionAsc(user.getId()).stream()
                .map(ServerFolderResponse::from)
                .toList();
    }

    /** Creates a folder at the end of the user's list, rejecting a duplicate name. */
    @Transactional
    public ServerFolderResponse createFolder(UserRow user, FolderNameRequest request) {
        if (this.serverFolderRepository.findByUserIdAndNameIgnoreCase(user.getId(), request.name()).isPresent()) {
            throw new ConflictException("A folder named \"%s\" already exists".formatted(request.name()));
        }
        int position = (int) this.serverFolderRepository.countByUserId(user.getId());
        return ServerFolderResponse.from(
                this.serverFolderRepository.save(new ServerFolderRow(request.name(), user.getId(), position))
        );
    }

    /** Stores a new ordering, requiring exactly the user's own folder ids. */
    @Transactional
    public List<ServerFolderResponse> reorderFolders(UserRow user, ReorderServerFoldersRequest request) {
        List<ServerFolderRow> folders = this.serverFolderRepository.findByUserIdOrderByPositionAsc(user.getId());
        if (request.folderIds().size() != folders.size()) {
            throw new BadRequestException("Folder order must include every folder");
        }

        Map<Long, ServerFolderRow> foldersById = folders.stream()
                .collect(Collectors.toMap(ServerFolderRow::getId, Function.identity()));
        if (!foldersById.keySet().equals(new HashSet<>(request.folderIds()))) {
            throw new BadRequestException("Folder order contains unknown folders");
        }

        for (int index = 0; index < request.folderIds().size(); index++) {
            foldersById.get(request.folderIds().get(index)).setPosition(index);
        }

        this.serverFolderRepository.saveAll(folders);
        return listFolders(user);
    }

    /** Folder name per server for this user, for the servers that are in one. */
    public Map<Long, String> findFolderNamesByServerIds(long userId, List<Long> serverIds) {
        if (serverIds.isEmpty()) {
            return Map.of();
        }
        return this.serverFolderAssignmentRepository.findFolderNamesByUserIdAndServerIds(userId, serverIds).stream()
                .collect(Collectors.toMap(ServerFolderNameRow::serverId, ServerFolderNameRow::name));
    }

    /**
     * Moves the server into the named folder, creating it if needed, or clears the assignment when the name is blank.
     */
    @Transactional
    public String updateServerFolder(UserRow user, ServerRow server, String folderName) {
        if (folderName == null || folderName.isBlank()) {
            this.serverFolderAssignmentRepository.deleteByServerIdAndUserId(server.getId(), user.getId());
            return null;
        }

        ServerFolderRow folder = this.serverFolderRepository
                .findByUserIdAndNameIgnoreCase(user.getId(), folderName)
                .orElseGet(() -> {
                    int position = (int) this.serverFolderRepository.countByUserId(user.getId());
                    return this.serverFolderRepository.save(
                            new ServerFolderRow(folderName, user.getId(), position)
                    );
                });

        this.serverFolderAssignmentRepository.deleteByServerIdAndUserId(server.getId(), user.getId());
        this.serverFolderAssignmentRepository.save(new ServerFolderAssignmentRow(folder.getId(), server.getId()));
        return folder.getName();
    }

    /** Renames one of the user's folders, rejecting a duplicate name. */
    @Transactional
    public ServerFolderResponse renameFolder(UserRow user, long folderId, FolderNameRequest request) {
        ServerFolderRow folder = requireUserFolder(user, folderId);
        if (this.serverFolderRepository.findByUserIdAndNameIgnoreCaseExcludingId(
                user.getId(), request.name(), folderId
        ).isPresent()) {
            throw new ConflictException("A folder named \"%s\" already exists".formatted(request.name()));
        }
        folder.setName(request.name());
        return ServerFolderResponse.from(this.serverFolderRepository.save(folder));
    }

    /** Deletes one of the user's folders. */
    @Transactional
    public void deleteFolder(UserRow user, long folderId) {
        ServerFolderRow folder = requireUserFolder(user, folderId);
        this.serverFolderRepository.delete(folder);
    }

    private ServerFolderRow requireUserFolder(UserRow user, long folderId) {
        return this.serverFolderRepository.findByIdAndUserId(folderId, user.getId())
                .orElseThrow(() -> new NotFoundException("Folder \"%s\" not found".formatted(folderId)));
    }
}
