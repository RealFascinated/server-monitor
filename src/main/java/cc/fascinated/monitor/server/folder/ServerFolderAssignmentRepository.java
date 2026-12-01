package cc.fascinated.monitor.server.folder;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

/** JPA repository for which of a user's folders each server sits in. */
public interface ServerFolderAssignmentRepository extends JpaRepository<ServerFolderAssignmentRow, Long> {
    /** Takes a server out of all of the user's folders. */
    @Modifying
    @Query("""
            DELETE FROM ServerFolderAssignmentRow a
            WHERE a.serverId = :serverId
              AND a.folderId IN (SELECT f.id FROM ServerFolderRow f WHERE f.userId = :userId)
            """)
    void deleteByServerIdAndUserId(@Param("serverId") long serverId, @Param("userId") long userId);

    /** Folder name the user chose for each of the given servers. */
    @Query("""
            SELECT new cc.fascinated.monitor.server.folder.ServerFolderNameRow(a.serverId, f.name)
            FROM ServerFolderAssignmentRow a
            JOIN ServerFolderRow f ON f.id = a.folderId
            WHERE f.userId = :userId AND a.serverId IN :serverIds
            """)
    List<ServerFolderNameRow> findFolderNamesByUserIdAndServerIds(
            @Param("userId") long userId,
            @Param("serverIds") List<Long> serverIds
    );
}
