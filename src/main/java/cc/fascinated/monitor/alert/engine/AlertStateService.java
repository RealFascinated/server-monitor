package cc.fascinated.monitor.alert.engine;

import cc.fascinated.monitor.alert.event.AlertEventService;
import static cc.fascinated.monitor.common.util.TransactionUtils.afterCommit;
import cc.fascinated.monitor.alert.event.AlertResolveReason;
import cc.fascinated.monitor.alert.group.AlertGroupRepository;
import cc.fascinated.monitor.alert.group.AlertGroupRow;
import cc.fascinated.monitor.alert.rule.AlertRuleRepository;
import cc.fascinated.monitor.alert.rule.AlertRuleRow;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.Set;

/**
 * Keeps the in-memory alert state consistent with rule, group and membership changes. In-memory work is deferred
 * until the surrounding transaction commits, so ingest threads cannot reload rows that are about to change.
 */
@Service
public class AlertStateService {
    private final AlertRuleRepository ruleRepository;
    private final AlertGroupRepository groupRepository;
    private final AlertEventService eventService;
    private final AlertRuleCache ruleCache;
    private final AlertEvaluator evaluator;

    public AlertStateService(AlertRuleRepository ruleRepository, AlertGroupRepository groupRepository,
                             AlertEventService eventService, AlertRuleCache ruleCache, AlertEvaluator evaluator) {
        this.ruleRepository = ruleRepository;
        this.groupRepository = groupRepository;
        this.eventService = eventService;
        this.ruleCache = ruleCache;
        this.evaluator = evaluator;
    }

    /** A member who loses access to a server leaves the groups that contained it, and their alerts for it close. */
    @Transactional
    public void onMemberRemoved(long serverId, long userId) {
        List<Long> groupIds = this.groupRepository.findByUserIdAndServerId(userId, serverId).stream()
                .map(AlertGroupRow::getId).toList();
        if (!groupIds.isEmpty()) {
            Collection<Long> ruleIds = this.ruleRepository.findIdsByGroupIds(groupIds);
            this.groupRepository.removeServerFromUserGroups(userId, serverId);
            membershipChanged(Set.of(serverId), ruleIds);
        } else {
            membershipChanged(Set.of(serverId), List.of());
        }
    }

    /** Adds the server to the new member's auto-add groups and refreshes the affected alert state. */
    @Transactional
    public void onMemberAdded(long serverId, long userId) {
        for (AlertGroupRow group : this.groupRepository.findByUserIdAndAutoAddServersTrue(userId)) {
            group.getServerIds().add(serverId);
        }
        membershipChanged(Set.of(serverId), List.of());
    }

    /**
     * A rule was created, edited, toggled or deleted. {@code resetState} is true when what its open alerts mean
     * changed (evaluation fields edited, rule disabled or deleted): they are closed as rule-changed and the
     * in-memory state is dropped. Every server of the rule's group has its cached snapshot invalidated.
     * Call before deleting a rule row.
     */
    public void ruleChanged(AlertRuleRow rule, boolean resetState) {
        if (resetState) {
            this.eventService.closeOpen(List.of(rule.getId()), AlertResolveReason.RULE_CHANGED);
            afterCommit(() -> this.evaluator.purgeRules(List.of(rule.getId())));
        }
        this.groupRepository.findById(rule.getGroupId())
                .ifPresent(group -> invalidateServers(group.getServerIds()));
    }

    /**
     * A group was created, edited, deleted or toggled. {@code resetState} closes and purges the alerts of all its
     * rules (group disabled or deleted); its servers' cached snapshots are invalidated either way. Call before
     * deleting a group row.
     */
    public void groupChanged(AlertGroupRow group, boolean resetState) {
        if (resetState) {
            Collection<Long> ruleIds = this.ruleRepository.findIdsByGroupIds(List.of(group.getId()));
            if (!ruleIds.isEmpty()) {
                this.eventService.closeOpen(ruleIds, AlertResolveReason.RULE_CHANGED);
                afterCommit(() -> this.evaluator.purgeRules(ruleIds));
            }
        }
        invalidateServers(group.getServerIds());
    }

    /**
     * Servers joined or left rules' scope. For each server in {@code serverIds}, alerts of {@code retiredRuleIds}
     * on it are closed and purged (pass empty when servers only joined), then its cache entry is invalidated.
     */
    public void membershipChanged(Collection<Long> serverIds, Collection<Long> retiredRuleIds) {
        List<Long> servers = List.copyOf(serverIds);
        if (!retiredRuleIds.isEmpty()) {
            for (long serverId : servers) {
                this.eventService.closeOpenForServer(retiredRuleIds, serverId, AlertResolveReason.RULE_CHANGED);
            }
            List<Long> rules = List.copyOf(retiredRuleIds);
            afterCommit(() -> servers.forEach(serverId -> this.evaluator.purgeServerRules(rules, serverId)));
        }
        invalidateServers(servers);
    }

    /** Destinations of some groups changed: only the servers of those groups hold stale destination ids. */
    public void destinationsChanged(Collection<Long> serverIds) {
        invalidateServers(serverIds);
    }

    private void invalidateServers(Collection<Long> serverIds) {
        // copied now: callers pass live entity collections that may not be readable after commit
        List<Long> snapshot = List.copyOf(serverIds);
        afterCommit(() -> snapshot.forEach(this.ruleCache::invalidate));
    }
}
