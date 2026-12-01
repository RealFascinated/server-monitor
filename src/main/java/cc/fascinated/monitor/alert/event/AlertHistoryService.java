package cc.fascinated.monitor.alert.event;

import cc.fascinated.monitor.alert.engine.AlertEvaluator;
import cc.fascinated.monitor.alert.rule.AlertRuleRepository;
import cc.fascinated.monitor.alert.rule.AlertRuleRow;
import cc.fascinated.monitor.common.exception.impl.ConflictException;
import cc.fascinated.monitor.common.exception.impl.NotFoundException;
import cc.fascinated.monitor.common.web.Pagination;
import cc.fascinated.monitor.user.UserRow;
import cc.fascinated.monitor.alert.group.AlertLookups;
import jakarta.persistence.criteria.Subquery;
import org.jetbrains.annotations.Nullable;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** The alert log: events for the caller's own rules only. */
@Service
public class AlertHistoryService {
    private final AlertEventRepository eventRepository;
    private final AlertRuleRepository ruleRepository;
    private final AlertEvaluator evaluator;
    private final AlertLookups lookups;

    public AlertHistoryService(AlertEventRepository eventRepository, AlertRuleRepository ruleRepository,
                               AlertEvaluator evaluator, AlertLookups lookups) {
        this.evaluator = evaluator;
        this.eventRepository = eventRepository;
        this.ruleRepository = ruleRepository;
        this.lookups = lookups;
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
                        PageRequest.of(callback.skip() / callback.limit(), callback.limit(),
                                Sort.by(Sort.Direction.DESC, "startedAt", "id"))).getContent()));
    }

    /** How many of the caller's alerts are firing right now (silenced ones excluded), for the sidebar badge. */
    @Transactional(readOnly = true)
    public long firingCount(UserRow user) {
        return this.eventRepository.count(ownedBy(user.getId()).and((root, query, cb) -> cb.and(
                cb.isNull(root.get("resolvedAt")), cb.isNull(root.get("silencedAt")))));
    }

    /**
     * Mutes a firing alert until its value gets worse than it is now, or lifts the mute. Only open events can
     * change; unsilencing one that is not silenced does nothing.
     */
    @Transactional
    public void setSilenced(UserRow user, long eventId, boolean silenced) {
        AlertEventRow event = requireOwnedOpenEvent(user, eventId);
        if (silenced) {
            silence(event);
        } else {
            this.evaluator.unsilence(event.getRuleId(), event.getServerId(), event.getSeriesKey());
            this.eventRepository.unsilenceOpenEvent(eventId);
        }
    }

    private void silence(AlertEventRow event) {
        long eventId = event.getId();
        Double baseline = this.evaluator.silence(event.getRuleId(), event.getServerId(), event.getSeriesKey());
        double value = baseline != null ? baseline : event.getPeakValue();
        if (this.eventRepository.silenceOpenEvent(eventId, Instant.now(), value) == 0) {
            throw new ConflictException("That alert is no longer firing");
        }
    }

    private AlertEventRow requireOwnedOpenEvent(UserRow user, long eventId) {
        AlertEventRow event = this.eventRepository.findById(eventId)
                .orElseThrow(() -> new NotFoundException("Alert event not found"));
        this.ruleRepository.findById(event.getRuleId())
                .filter(rule -> rule.getUserId().equals(user.getId()))
                .orElseThrow(() -> new NotFoundException("Alert event not found"));
        if (event.getResolvedAt() != null) {
            throw new ConflictException("That alert is no longer firing");
        }
        return event;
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
        Map<Long, AlertRuleRow> rules = this.lookups.rules(ruleIds);
        Set<Long> serverIds = events.stream().map(AlertEventRow::getServerId).collect(Collectors.toSet());
        Map<Long, String> serverNames = this.lookups.serverNames(serverIds);
        return events.stream().map(event -> AlertEventResponse.from(event, rules.get(event.getRuleId()),
                serverNames.get(event.getServerId()))).toList();
    }
}
