package cc.fascinated.monitor.mcp.tool;

import cc.fascinated.monitor.alert.rule.AlertRulePatch;
import cc.fascinated.monitor.alert.model.MonitorAlertProperties;
import cc.fascinated.monitor.alert.rule.AlertRuleRequest;
import cc.fascinated.monitor.alert.rule.AlertRuleService;
import cc.fascinated.monitor.alert.rule.AlertRuleValidator;
import cc.fascinated.monitor.mcp.support.McpAuth;
import cc.fascinated.monitor.mcp.support.McpJson;
import cc.fascinated.monitor.mcp.support.RequiresScope;
import cc.fascinated.monitor.metrics.shared.domain.AlertOperator;
import cc.fascinated.monitor.metrics.shared.domain.AlertSeverity;
import cc.fascinated.monitor.user.UserRow;
import cc.fascinated.monitor.user.token.ApiTokenScope;
import io.modelcontextprotocol.common.McpTransportContext;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

import java.util.Map;

/** MCP tool that updates an existing alert rule. */
@Component
public class UpdateAlertRuleTool {
    private final McpAuth auth;
    private final AlertRuleService ruleService;

    public UpdateAlertRuleTool(McpAuth auth, AlertRuleService ruleService) {
        this.auth = auth;
        this.ruleService = ruleService;
    }

    /** Applies the given changes to a rule and returns it as the rule list shows it. */
    @RequiresScope(ApiTokenScope.ALERTS_WRITE)
    @McpTool(name = "update_alert_rule", description = """
            Changes an alert rule. Pass ruleId plus only the fields to change; the rest keep their current values \
            (see list_alert_rules), and the same limits as create_alert_rule apply. This is also how to disable or \
            re-enable a rule (enabled). A rule cannot move to another group: create a new one there and delete \
            this one. Changing metric, labels, operator, threshold, recoveryThreshold or windowSeconds, or \
            disabling the rule, resolves its open alerts; they fire again on the next evaluation if still true. \
            Use preview_alert_rule to check a new threshold first. Returns the updated rule.""")
    public String updateAlertRule(
            McpTransportContext context,
            @McpToolParam(description = "Rule id from list_alert_rules") long ruleId,
            @McpToolParam(description = "New rule name, at most " + AlertRuleRequest.MAX_NAME_LENGTH + " characters; \"\" removes it", required = false) String name,
            @McpToolParam(description = "New metric id from list_metrics with alertable=true; also pass labels ({} for none) if the current filter does not fit the new metric", required = false) String metric,
            @McpToolParam(description = "New label filter, replacing the old one entirely; {} matches every series", required = false) Map<String, String> labels,
            @McpToolParam(description = "MORE_THAN or LESS_THAN; also pass a recoveryThreshold on the new side if the rule has one", required = false) AlertOperator operator,
            @McpToolParam(description = "New threshold in the metric's unit", required = false) Double threshold,
            @McpToolParam(description = "New recovery threshold; set it equal to threshold to remove the hysteresis", required = false) Double recoveryThreshold,
            @McpToolParam(description = "New averaging window in seconds: 0 turns averaging off, otherwise " + AlertRuleValidator.MIN_WINDOW_SECONDS + "-" + MonitorAlertProperties.DEFAULT_MAX_WINDOW_SECONDS, required = false) Integer windowSeconds,
            @McpToolParam(description = "WARNING or CRITICAL", required = false) AlertSeverity severity,
            @McpToolParam(description = "New repeat interval in seconds, " + AlertRuleRequest.MIN_REPEAT_SECONDS + "-" + AlertRuleRequest.MAX_REPEAT_SECONDS + "; 0 stops repeat notifications", required = false) Integer repeatIntervalSeconds,
            @McpToolParam(description = "Enable or disable the rule", required = false) Boolean enabled
    ) {
        UserRow user = this.auth.user(context);
        return McpJson.write(this.ruleService.patch(user, ruleId, new AlertRulePatch(name, metric, labels, operator,
                threshold, recoveryThreshold, windowSeconds, severity, repeatIntervalSeconds, enabled)));
    }
}
