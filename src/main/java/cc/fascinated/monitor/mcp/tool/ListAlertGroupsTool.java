package cc.fascinated.monitor.mcp.tool;

import cc.fascinated.monitor.alert.group.AlertGroupResponse;
import cc.fascinated.monitor.alert.group.AlertGroupService;
import cc.fascinated.monitor.mcp.support.McpAuth;
import cc.fascinated.monitor.mcp.support.McpJson;
import cc.fascinated.monitor.mcp.support.RequiresScope;
import cc.fascinated.monitor.user.UserRow;
import cc.fascinated.monitor.user.token.ApiTokenScope;
import io.modelcontextprotocol.common.McpTransportContext;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

/** MCP tool that lists alert groups with their servers and destinations. */
@Component
public class ListAlertGroupsTool {
    private final McpAuth auth;
    private final AlertGroupService groupService;

    public ListAlertGroupsTool(McpAuth auth, AlertGroupService groupService) {
        this.auth = auth;
        this.groupService = groupService;
    }

    /** Lists the user's groups, or just one when asked. */
    @RequiresScope(ApiTokenScope.ALERTS_READ)
    @McpTool(name = "list_alert_groups", description = """
            Lists alert groups. Alert groups are account-wide and rules belong to a group, never to a server: a \
            server is covered by the rules of every group it is a member of, and a group notifies all of its \
            destinations. Each group has servers (its members, id and name), destinations (id and name; empty = \
            notifies nobody), enabled (a disabled group evaluates none of its rules), autoAddServers (new servers \
            join it automatically), defaultGroup (the account's built-in group, which cannot be deleted), \
            ruleCount, and firingCount (its alerts open right now, silenced ones excluded). To exclude a server \
            from a group's alerts, remove it with set_alert_group_servers; list its rules with list_alert_rules.""")
    public String listAlertGroups(
            McpTransportContext context,
            @McpToolParam(description = "Return only this group (still as a one-element list)", required = false) Long groupId
    ) {
        UserRow user = this.auth.require(context, ApiTokenScope.ALERTS_READ);
        return McpJson.write(this.groupService.list(user, groupId));
    }
}
