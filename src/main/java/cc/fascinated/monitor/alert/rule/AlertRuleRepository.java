package cc.fascinated.monitor.alert.rule;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** JPA repository for alert rules. */
public interface AlertRuleRepository extends JpaRepository<AlertRuleRow, Long> {

    /** The user's rules, newest first. */
    List<AlertRuleRow> findByUserIdOrderByIdDesc(long userId);

    /** Rules in one group, newest first. */
    List<AlertRuleRow> findByGroupIdOrderByIdDesc(long groupId);

    /** Rules across several groups. */
    List<AlertRuleRow> findByGroupIdIn(Collection<Long> groupIds);

    /** A rule, provided it belongs to the user. */
    Optional<AlertRuleRow> findByIdAndUserId(long id, long userId);

    /** How many rules the user has, for the per-user limit. */
    long countByUserId(long userId);

    /** Rules a server inherits from the enabled groups it is in, for owners who still have access to it. */
    @Query("""
            SELECT r FROM AlertRuleRow r
            WHERE r.groupId IN (SELECT g.id FROM AlertGroupRow g WHERE :serverId MEMBER OF g.serverIds AND g.enabled = true)
            AND EXISTS (SELECT 1 FROM ServerMemberRow m WHERE m.serverId = :serverId AND m.userId = r.userId)
            """)
    List<AlertRuleRow> findApplicableToServer(@Param("serverId") long serverId);

    /** Ids of the rules in the given groups. */
    @Query("SELECT r.id FROM AlertRuleRow r WHERE r.groupId IN :groupIds")
    List<Long> findIdsByGroupIds(@Param("groupIds") Collection<Long> groupIds);
}
