package cc.fascinated.monitor.server.folder;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/** JPA repository for users' server folders. */
public interface ServerFolderRepository extends JpaRepository<ServerFolderRow, Long> {
    /** The user's folders in display order. */
    List<ServerFolderRow> findByUserIdOrderByPositionAsc(long userId);

    /** How many folders the user has, used to place a new one last. */
    long countByUserId(long userId);

    /** A folder, provided it belongs to the user. */
    Optional<ServerFolderRow> findByIdAndUserId(long id, long userId);

    /** The user's folder with this name, ignoring case. */
    @Query("SELECT f FROM ServerFolderRow f WHERE f.userId = :userId AND LOWER(f.name) = LOWER(:name)")
    Optional<ServerFolderRow> findByUserIdAndNameIgnoreCase(@Param("userId") long userId, @Param("name") String name);

    /** Another of the user's folders with this name, ignoring case, for rename conflict checks. */
    @Query("SELECT f FROM ServerFolderRow f WHERE f.userId = :userId AND LOWER(f.name) = LOWER(:name) AND f.id <> :folderId")
    Optional<ServerFolderRow> findByUserIdAndNameIgnoreCaseExcludingId(
            @Param("userId") long userId,
            @Param("name") String name,
            @Param("folderId") long folderId
    );
}
