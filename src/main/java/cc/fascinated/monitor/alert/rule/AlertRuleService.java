package cc.fascinated.monitor.alert.rule;

import cc.fascinated.monitor.alert.engine.AlertStateService;
import cc.fascinated.monitor.alert.group.AlertLookups;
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
import java.util.TreeMap;
import java.util.stream.Collectors;

/** CRUD and enable/disable for alert rules, keeping alert state in step with each change. */
@Service
public class AlertRuleService {
    private final AlertRuleRepository ruleRepository;
    private final AlertGroupRepository groupRepository;
    private final AlertRuleValidator validator;
    private final AlertStateService stateService;
    private final MonitorAlertProperties properties;
    private final AlertLookups lookups;
    private final Validator beanValidator;

    public AlertRuleService(AlertRuleRepository ruleRepository, AlertGroupRepository groupRepository,
                            AlertRuleValidator validator, AlertStateService stateService,
                            MonitorAlertProperties properties, AlertLookups lookups, Validator beanValidator) {
        this.ruleRepository = ruleRepository;
        this.groupRepository = groupRepository;
        this.validator = validator;
        this.stateService = stateService;
        this.properties = properties;
        this.lookups = lookups;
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
        Integer repeat = patch.repeatIntervalSeconds() == null ? row.getRepeatIntervalSeconds()
                : patch.repeatIntervalSeconds() == 0 ? null : patch.repeatIntervalSeconds();
        AlertRuleRequest request = new AlertRuleRequest(
                row.getGroupId(),
                patch.name() != null ? patch.name() : row.getName(),
                patch.metric() != null ? patch.metric() : row.getMetric(),
                patch.labelFilter() != null ? patch.labelFilter() : row.getLabelFilter(),
                patch.operator() != null ? patch.operator() : row.getOperator(),
                patch.threshold() != null ? patch.threshold() : row.getThreshold(),
                patch.recoveryThreshold() != null ? patch.recoveryThreshold() : row.getRecoveryThreshold(),
                patch.windowSeconds() != null ? patch.windowSeconds() : row.getWindowSeconds(),
                patch.severity() != null ? patch.severity() : row.getSeverity(),
                repeat,
                patch.enabled() != null ? patch.enabled() : row.isEnabled());
        RequestValidation.require(this.beanValidator, request);
        return applyUpdate(row, request);
    }

    private AlertRuleResponse applyUpdate(AlertRuleRow row, AlertRuleRequest request) {
        if (!Objects.equals(row.getGroupId(), request.groupId())) {
            throw new BadRequestException("An alert cannot move to another group, create a new alert instead");
        }
        String before = evaluationFingerprint(row);
        apply(row, request, row.isEnabled());
        this.ruleRepository.flush();
        this.stateService.ruleChanged(row, !before.equals(evaluationFingerprint(row)) || !row.isEnabled());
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
        AlertRuleValidator.Definition definition = this.validator.validate(request.metric(), request.labelFilter(),
                request.operator(), request.threshold(), request.recoveryThreshold(), request.windowSeconds());
        String name = request.name() == null || request.name().isBlank() ? null : request.name().trim();
        row.setName(name);
        row.setMetric(definition.metric());
        row.setLabelFilter(definition.labelFilter());
        row.setOperator(definition.spec().operator());
        row.setThreshold(definition.spec().threshold());
        row.setRecoveryThreshold(definition.spec().recoveryThreshold());
        row.setWindowSeconds(definition.spec().windowSeconds());
        row.setSeverity(request.severity());
        row.setRepeatIntervalSeconds(request.repeatIntervalSeconds());
        row.setEnabled(request.enabled() != null ? request.enabled() : enabledWhenUnset);
    }

    private AlertGroupRow requireGroup(UserRow user, long groupId) {
        return this.groupRepository.findByIdAndUserId(groupId, user.getId())
                .orElseThrow(() -> new BadRequestException("Choose one of your own alert groups"));
    }

    private AlertRuleRow require(UserRow user, long id) {
        return this.ruleRepository.findByIdAndUserId(id, user.getId())
                .orElseThrow(() -> new NotFoundException("Alert rule not found"));
    }

    /** What decides whether existing alert state is still meaningful; notification-only fields are excluded. */
    private static String evaluationFingerprint(AlertRuleRow row) {
        return String.join("|", row.getMetric(), new TreeMap<>(row.getLabelFilter()).toString(),
                row.getOperator().name(), Double.toString(row.getThreshold()), String.valueOf(row.getRecoveryThreshold()),
                Integer.toString(row.getWindowSeconds()));
    }

    private AlertRuleResponse toResponse(AlertRuleRow row) {
        return toResponses(List.of(row)).getFirst();
    }

    private List<AlertRuleResponse> toResponses(List<AlertRuleRow> rows) {
        if (rows.isEmpty()) {
            return List.of();
        }
        Map<Long, String> groupNames = this.lookups.groupNames(
                rows.stream().map(AlertRuleRow::getGroupId).collect(Collectors.toSet()));
        Map<Long, AlertRuleEventStat> stats = this.lookups.ruleStats(rows.stream().map(AlertRuleRow::getId).toList());
        return rows.stream().map(row -> AlertRuleResponse.from(row, groupNames.get(row.getGroupId()),
                stats.get(row.getId()))).toList();
    }
}
