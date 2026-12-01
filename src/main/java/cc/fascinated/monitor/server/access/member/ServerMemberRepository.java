package cc.fascinated.monitor.server.access.member;

import cc.fascinated.monitor.server.access.role.ServerRole;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/** JPA repository for server memberships. */
public interface ServerMemberRepository extends JpaRepository<ServerMemberRow, ServerMemberId> {
    /** True when the user is already a member of the server. */
    boolean existsByServerIdAndUserId(long serverId, long userId);

    /** The user's membership on the server, if they have one. */
    Optional<ServerMemberRow> findByServerIdAndUserId(long serverId, long userId);

    /** The member holding a role on the server, such as its owner. */
    Optional<ServerMemberRow> findByServerIdAndRole(long serverId, ServerRole role);

    /** Every membership on one server. */
    List<ServerMemberRow> findByServerId(long serverId);

    /** Every membership the user holds. */
    List<ServerMemberRow> findByUserId(long userId);

    /** Ids of the servers the user belongs to. */
    @Query("SELECT sm.serverId FROM ServerMemberRow sm WHERE sm.userId = :userId")
    List<Long> findServerIdsByUserId(@Param("userId") long userId);

    /** Removes a membership. */
    void deleteByServerIdAndUserId(long serverId, long userId);
}
