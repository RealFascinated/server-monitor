package cc.fascinated.monitor.server.folder;

import jakarta.validation.constraints.NotEmpty;

import java.util.List;

/** Request body listing every folder id in its new order. */
public record ReorderServerFoldersRequest(@NotEmpty List<Long> folderIds) {}
