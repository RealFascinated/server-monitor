package cc.fascinated.monitor.alert.event;

import cc.fascinated.monitor.alert.model.AlertResolveReason;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** JPA repository for alert events, with the targeted updates used to open and close them. */
public interface AlertEventRepository extends JpaRepository<AlertEventRow, Long>, JpaSpecificationExecutor<AlertEventRow> {

    /** The still-open event for this rule, server and series, if there is one. */
    Optional<AlertEventRow> findFirstByRuleIdAndServerIdAndSeriesKeyAndResolvedAtIsNull(
            long ruleId, long serverId, String seriesKey);

    /** Every event still open. */
    List<AlertEventRow> findByResolvedAtIsNull();

    /** Open and silenced alert counts plus the last firing time, per rule. */
    @Query("""
            SELECT new cc.fascinated.monitor.alert.event.AlertRuleEventStat(
                e.ruleId,
                COUNT(CASE WHEN e.resolvedAt IS NULL AND e.silencedAt IS NULL THEN 1 END),
                COUNT(CASE WHEN e.resolvedAt IS NULL AND e.silencedAt IS NOT NULL THEN 1 END),
                MAX(e.startedAt))
            FROM AlertEventRow e
            WHERE e.ruleId IN :ruleIds
            GROUP BY e.ruleId
            """)
    List<AlertRuleEventStat> statsByRuleIds(@Param("ruleIds") Collection<Long> ruleIds);

    /** Closes every open event of the given rules with the reason. */
    @Modifying(flushAutomatically = true)
    @Query("""
            UPDATE AlertEventRow e SET e.resolvedAt = :resolvedAt, e.resolveReason = :reason
            WHERE e.ruleId IN :ruleIds AND e.resolvedAt IS NULL
            """)
    int closeOpenEvents(
            @Param("ruleIds") Collection<Long> ruleIds,
            @Param("resolvedAt") Instant resolvedAt,
            @Param("reason") AlertResolveReason reason
    );

    /** Closes the open events of the given rules on one server. */
    @Modifying(flushAutomatically = true)
    @Query("""
            UPDATE AlertEventRow e SET e.resolvedAt = :resolvedAt, e.resolveReason = :reason
            WHERE e.ruleId IN :ruleIds AND e.serverId = :serverId AND e.resolvedAt IS NULL
            """)
    int closeOpenEventsForServer(
            @Param("ruleIds") Collection<Long> ruleIds,
            @Param("serverId") long serverId,
            @Param("resolvedAt") Instant resolvedAt,
            @Param("reason") AlertResolveReason reason
    );

    /** Targeted updates so a concurrent resolve by the dispatcher is never overwritten with a stale row. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            UPDATE AlertEventRow e SET e.silencedAt = :at, e.silencedValue = :value
            WHERE e.id = :id AND e.resolvedAt IS NULL
            """)
    int silenceOpenEvent(@Param("id") long id, @Param("at") Instant at, @Param("value") double value);

    /** Clears the silence on an event that is still open. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            UPDATE AlertEventRow e SET e.silencedAt = NULL, e.silencedValue = NULL
            WHERE e.id = :id AND e.resolvedAt IS NULL
            """)
    int unsilenceOpenEvent(@Param("id") long id);
}
