package cc.fascinated.monitor.alert.event;

import cc.fascinated.monitor.alert.rule.AlertRuleRepository;
import cc.fascinated.monitor.alert.rule.AlertRuleRow;
import cc.fascinated.monitor.server.domain.ServerRepository;
import cc.fascinated.monitor.server.domain.ServerRow;
import cc.fascinated.monitor.common.web.Pagination;
import cc.fascinated.monitor.user.UserRow;
import jakarta.persistence.criteria.Subquery;
import org.jetbrains.annotations.Nullable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/** The alert log: events for the caller's own rules only. */
@Service
public class AlertHistoryService {
    private final AlertEventRepository eventRepository;
    private final AlertRuleRepository ruleRepository;
    private final ServerRepository serverRepository;

    public AlertHistoryService(AlertEventRepository eventRepository, AlertRuleRepository ruleRepository,
                               ServerRepository serverRepository) {
        this.eventRepository = eventRepository;
        this.ruleRepository = ruleRepository;
        this.serverRepository = serverRepository;
    }

    /** One page of the user's alert events matching the filters. */
    @Transactional(readOnly = true)
    public Pagination.Page<AlertEventResponse> list(UserRow user, int page, int count, @Nullable Long ruleId,
                                                    @Nullable Long groupId, @Nullable Long serverId,
                                                    @Nullable AlertEventState state) {
        Pagination.requirePageSize(count);
        Specification<AlertEventRow> spec = ownedBy(user.getId());
        if (ruleId != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("ruleId"), ruleId));
        }
        if (groupId != null) {
            spec = spec.and((root, query, cb) -> {
                Subquery<Long> rules = query.subquery(Long.class);
                var rule = rules.from(AlertRuleRow.class);
                rules.select(rule.get("id")).where(cb.equal(rule.get("groupId"), groupId));
                return root.get("ruleId").in(rules);
            });
        }
        if (serverId != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("serverId"), serverId));
        }
        if (state == AlertEventState.FIRING) {
            spec = spec.and((root, query, cb) -> cb.isNull(root.get("resolvedAt")));
        } else if (state == AlertEventState.RESOLVED) {
            spec = spec.and((root, query, cb) -> cb.isNotNull(root.get("resolvedAt")));
        }
        Specification<AlertEventRow> finalSpec = spec;
        return new Pagination<AlertEventResponse>(count, this.eventRepository.count(finalSpec))
                .getPage(page, callback -> toResponses(this.eventRepository.findAll(finalSpec,
                        callback.toPageRequest(Sort.by(Sort.Direction.DESC, "startedAt", "id"))).getContent()));
    }

    /** How many of the caller's alerts are firing right now (silenced ones excluded), for the sidebar badge. */
    @Transactional(readOnly = true)
    public long firingCount(UserRow user) {
        return this.eventRepository.count(ownedBy(user.getId()).and((root, query, cb) -> cb.and(
                cb.isNull(root.get("resolvedAt")), cb.isNull(root.get("silencedAt")))));
    }

    private static Specification<AlertEventRow> ownedBy(long userId) {
        return (root, query, cb) -> {
            Subquery<Long> rules = query.subquery(Long.class);
            var rule = rules.from(AlertRuleRow.class);
            rules.select(rule.get("id")).where(cb.equal(rule.get("userId"), userId));
            return root.get("ruleId").in(rules);
        };
    }

    private List<AlertEventResponse> toResponses(List<AlertEventRow> events) {
        Set<Long> ruleIds = events.stream().map(AlertEventRow::getRuleId).collect(Collectors.toSet());
        Map<Long, AlertRuleRow> rules = this.ruleRepository.findAllById(ruleIds).stream()
                .collect(Collectors.toMap(AlertRuleRow::getId, Function.identity()));
        Set<Long> serverIds = events.stream().map(AlertEventRow::getServerId).collect(Collectors.toSet());
        Map<Long, String> serverNames = this.serverRepository.findAllById(serverIds).stream()
                .collect(Collectors.toMap(ServerRow::getId, ServerRow::getServerName));
        return events.stream().map(event -> AlertEventResponse.from(event, rules.get(event.getRuleId()),
                serverNames.get(event.getServerId()))).toList();
    }
}
