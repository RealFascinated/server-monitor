package cc.fascinated.monitor.alert.group;

import cc.fascinated.monitor.alert.rule.AlertRuleRepository;
import cc.fascinated.monitor.alert.rule.AlertRuleRequest;
import cc.fascinated.monitor.alert.rule.AlertRuleRow;
import cc.fascinated.monitor.alert.rule.AlertRuleValidator;
import cc.fascinated.monitor.metrics.shared.domain.AlertInfo;
import cc.fascinated.monitor.metrics.server.catalog.VmMetricCatalog;
import cc.fascinated.monitor.metrics.server.model.VmGaugeSeries;
import cc.fascinated.monitor.user.UserRegisteredEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;

/**
 * Seeds a new user with a "Default" alert group holding the rules every series flags through
 * {@link AlertInfo#defaultRule()} (CPU, memory, disk, temperature, ...). The group picks up every server the user
 * gains access to. The group starts disabled so nothing fires until the user opts in. Rules have no destination
 * until the user adds one, but still record history and show in the firing count once the group is enabled.
 * Seeds new accounts by listening for {@link UserRegisteredEvent}, so auth never depends on alerting.
 */
@Service
public class DefaultAlertRuleSeeder {
    static final String DEFAULT_GROUP_NAME = "Default";

    private final AlertGroupRepository groupRepository;
    private final AlertRuleRepository ruleRepository;
    private final AlertRuleValidator validator;

    public DefaultAlertRuleSeeder(AlertGroupRepository groupRepository, AlertRuleRepository ruleRepository,
                                  AlertRuleValidator validator) {
        this.groupRepository = groupRepository;
        this.ruleRepository = ruleRepository;
        this.validator = validator;
    }

    /** Gives a freshly registered account its default group, in the registration transaction. */
    @EventListener
    public void onUserRegistered(UserRegisteredEvent event) {
        AlertGroupRow group = this.groupRepository.save(
                AlertGroupRow.defaultGroup(event.userId(), DEFAULT_GROUP_NAME, Instant.now()));
        addTo(event.userId(), group.getId());
    }

    /** How many rules {@link #addTo} creates, so callers can enforce the per-user rule cap first. */
    public int defaultRuleCount() {
        return defaultSeries().size();
    }

    /** Adds the default rules to an existing group. */
    public void addTo(long userId, long groupId) {
        Instant now = Instant.now();
        this.ruleRepository.saveAll(defaultSeries().stream()
                .map(series -> toRule(userId, groupId, series, now))
                .toList());
    }

    private static List<VmGaugeSeries> defaultSeries() {
        return VmMetricCatalog.alertable().values().stream()
                .filter(series -> series.alertInfo() != null && series.alertInfo().defaultRule() != null)
                .sorted(Comparator.comparing(VmGaugeSeries::metricName))
                .toList();
    }

    /** Goes through the same validation and normalisation as a rule the user creates. */
    private AlertRuleRow toRule(long userId, long groupId, VmGaugeSeries series, Instant now) {
        AlertInfo info = series.alertInfo();
        AlertInfo.DefaultRule defaults = info.defaultRule();
        AlertRuleRequest request = new AlertRuleRequest(groupId, info.label(), series.metricName(), null,
                info.operator(), info.threshold(), null, defaults.windowSeconds(), defaults.severity(), null, true);
        AlertRuleRow row = new AlertRuleRow(userId, groupId, now);
        row.apply(this.validator.normalise(request.toDefinition(true)));
        return row;
    }
}
