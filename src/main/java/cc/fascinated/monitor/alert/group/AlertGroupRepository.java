package cc.fascinated.monitor.alert.group;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** JPA repository for alert rule groups. */
public interface AlertGroupRepository extends JpaRepository<AlertGroupRow, Long> {

    /** The user's groups, oldest first. */
    List<AlertGroupRow> findByUserIdOrderByIdAsc(long userId);

    /** A group, provided it belongs to the user. */
    Optional<AlertGroupRow> findByIdAndUserId(long id, long userId);

    /** How many groups the user has, for the per-user limit. */
    long countByUserId(long userId);

    /** The user's groups that pick up every server they can see. */
    List<AlertGroupRow> findByUserIdAndAutoAddServersTrue(long userId);

    /** Groups with their destinations loaded, for the rule cache which copies them out with no session open. */
    @EntityGraph(attributePaths = "destinationIds")
    @Query("SELECT g FROM AlertGroupRow g WHERE g.id IN :groupIds")
    List<AlertGroupRow> findAllWithDestinationsByIds(@Param("groupIds") Collection<Long> groupIds);

    /** How many groups still notify this destination. */
    @Query("SELECT COUNT(g) FROM AlertGroupRow g WHERE :destinationId MEMBER OF g.destinationIds")
    long countByDestinationId(@Param("destinationId") long destinationId);

    /** Groups that still notify this destination. */
    @Query("SELECT g FROM AlertGroupRow g WHERE :destinationId MEMBER OF g.destinationIds")
    List<AlertGroupRow> findByDestinationId(@Param("destinationId") long destinationId);

    /** Groups of the user that notify nobody. */
    @Query("SELECT g FROM AlertGroupRow g WHERE g.userId = :userId AND g.destinationIds IS EMPTY")
    List<AlertGroupRow> findByUserIdWithoutDestinations(@Param("userId") long userId);

    /** Users who lack the default group, e.g. accounts that predate alerting. */
    @Query("SELECT u.id FROM UserRow u WHERE NOT EXISTS (SELECT 1 FROM AlertGroupRow g WHERE g.userId = u.id AND g.defaultGroup = true)")
    List<Long> findUserIdsWithoutDefaultGroup();

    /** Groups of one user that contain a server. */
    @Query("SELECT g FROM AlertGroupRow g WHERE g.userId = :userId AND :serverId MEMBER OF g.serverIds")
    List<AlertGroupRow> findByUserIdAndServerId(@Param("userId") long userId, @Param("serverId") long serverId);

    /** Drops a server out of every one of the user's groups. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = """
            DELETE FROM alert_group_servers
            WHERE server_id = :serverId AND group_id IN (SELECT id FROM alert_groups WHERE user_id = :userId)
            """, nativeQuery = true)
    int removeServerFromUserGroups(@Param("userId") long userId, @Param("serverId") long serverId);
}
