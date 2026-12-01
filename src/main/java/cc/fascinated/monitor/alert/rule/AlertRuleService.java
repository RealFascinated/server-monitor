package cc.fascinated.monitor.alert.rule;

import cc.fascinated.monitor.alert.engine.AlertStateService;
import cc.fascinated.monitor.alert.event.AlertEventService;
import cc.fascinated.monitor.alert.event.AlertRuleEventStat;
import cc.fascinated.monitor.alert.group.AlertGroupRepository;
import cc.fascinated.monitor.alert.group.AlertGroupRow;
import cc.fascinated.monitor.common.exception.impl.BadRequestException;
import cc.fascinated.monitor.common.exception.impl.ConflictException;
import cc.fascinated.monitor.common.exception.impl.NotFoundException;
import cc.fascinated.monitor.common.validation.RequestValidation;
import cc.fascinated.monitor.alert.model.MonitorAlertProperties;
import cc.fascinated.monitor.user.UserRow;
import jakarta.validation.Validator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/** CRUD and enable/disable for alert rules, keeping alert state in step with each change. */
@Service
public class AlertRuleService {
    private final AlertRuleRepository ruleRepository;
    private final AlertGroupRepository groupRepository;
    private final AlertRuleValidator validator;
    private final AlertStateService stateService;
    private final MonitorAlertProperties properties;
    private final AlertEventService eventService;
    private final Validator beanValidator;

    public AlertRuleService(AlertRuleRepository ruleRepository, AlertGroupRepository groupRepository,
                            AlertRuleValidator validator, AlertStateService stateService,
                            MonitorAlertProperties properties, AlertEventService eventService, Validator beanValidator) {
        this.ruleRepository = ruleRepository;
        this.groupRepository = groupRepository;
        this.validator = validator;
        this.stateService = stateService;
        this.properties = properties;
        this.eventService = eventService;
        this.beanValidator = beanValidator;
    }

    /** The user's rules matching the filter. */
    @Transactional(readOnly = true)
    public List<AlertRuleResponse> list(UserRow user, AlertRuleFilter filter) {
        if (filter.ruleId() != null) {
            return List.of(get(user, filter.ruleId()));
        }
        if (filter.groupId() == null) {
            return toResponses(this.ruleRepository.findByUserIdOrderByIdDesc(user.getId()));
        }
        requireGroup(user, filter.groupId());
        return toResponses(this.ruleRepository.findByGroupIdOrderByIdDesc(filter.groupId()));
    }

    /** One of the user's rules. */
    @Transactional(readOnly = true)
    public AlertRuleResponse get(UserRow user, long id) {
        return toResponse(require(user, id));
    }

    /** Creates a rule after validating its definition and the per-user limit. */
    @Transactional
    public AlertRuleResponse create(UserRow user, AlertRuleRequest request) {
        RequestValidation.require(this.beanValidator, request);
        if (this.ruleRepository.countByUserId(user.getId()) >= this.properties.getMaxRulesPerUser()) {
            throw new ConflictException("You can have at most %d alert rules".formatted(this.properties.getMaxRulesPerUser()));
        }
        AlertGroupRow group = requireGroup(user, request.groupId());
        AlertRuleRow row = new AlertRuleRow(user.getId(), group.getId(), Instant.now());
        apply(row, request, true);
        AlertRuleRow saved = this.ruleRepository.save(row);
        this.stateService.ruleChanged(saved, false);
        return toResponse(saved);
    }

    /** Updates a rule and resets the state of alerts whose meaning changed. */
    @Transactional
    public AlertRuleResponse update(UserRow user, long id, AlertRuleRequest request) {
        RequestValidation.require(this.beanValidator, request);
        return applyUpdate(require(user, id), request);
    }

    /** Merges a partial edit onto the stored rule and applies it in the same transaction, so no stale read is written back. */
    @Transactional
    public AlertRuleResponse patch(UserRow user, long id, AlertRulePatch patch) {
        AlertRuleRow row = require(user, id);
        AlertRuleRequest request = AlertRuleRequest.of(row.getGroupId(), row.definition().merge(patch));
        RequestValidation.require(this.beanValidator, request);
        return applyUpdate(row, request);
    }

    private AlertRuleResponse applyUpdate(AlertRuleRow row, AlertRuleRequest request) {
        if (!Objects.equals(row.getGroupId(), request.groupId())) {
            throw new BadRequestException("An alert cannot move to another group, create a new alert instead");
        }
        AlertRuleDefinition before = row.definition();
        apply(row, request, row.isEnabled());
        this.ruleRepository.flush();
        this.stateService.ruleChanged(row, before.invalidatesStateOf(row.definition()));
        return toResponse(row);
    }

    /** Enables or disables a rule, closing the alerts it had open. */
    @Transactional
    public AlertRuleResponse setEnabled(UserRow user, long id, boolean enabled) {
        AlertRuleRow row = require(user, id);
        row.setEnabled(enabled);
        this.stateService.ruleChanged(row, !enabled);
        return toResponse(row);
    }

    /** Deletes a rule after closing its open alerts. */
    @Transactional
    public void delete(UserRow user, long id) {
        AlertRuleRow row = require(user, id);
        this.stateService.ruleChanged(row, true);
        this.ruleRepository.delete(row);
    }

    private void apply(AlertRuleRow row, AlertRuleRequest request, boolean enabledWhenUnset) {
        row.apply(this.validator.normalise(request.toDefinition(enabledWhenUnset)));
    }

    private AlertGroupRow requireGroup(UserRow user, long groupId) {
        return this.groupRepository.findByIdAndUserId(groupId, user.getId())
                .orElseThrow(() -> new BadRequestException("Choose one of your own alert groups"));
    }

    private AlertRuleRow require(UserRow user, long id) {
        return this.ruleRepository.findByIdAndUserId(id, user.getId())
                .orElseThrow(() -> new NotFoundException("Alert rule not found"));
    }

    private AlertRuleResponse toResponse(AlertRuleRow row) {
        return toResponses(List.of(row)).getFirst();
    }

    private List<AlertRuleResponse> toResponses(List<AlertRuleRow> rows) {
        if (rows.isEmpty()) {
            return List.of();
        }
        Map<Long, String> groupNames = this.groupRepository.findAllById(
                rows.stream().map(AlertRuleRow::getGroupId).collect(Collectors.toSet())).stream()
                .collect(Collectors.toMap(AlertGroupRow::getId, AlertGroupRow::getName));
        Map<Long, AlertRuleEventStat> stats = this.eventService.ruleStats(rows.stream().map(AlertRuleRow::getId).toList());
        return rows.stream().map(row -> AlertRuleResponse.from(row, groupNames.get(row.getGroupId()),
                stats.get(row.getId()))).toList();
    }
}
