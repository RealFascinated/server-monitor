package cc.fascinated.monitor.mcp.tool;

import cc.fascinated.monitor.alert.group.AlertGroupService;
import cc.fascinated.monitor.common.exception.impl.BadRequestException;
import cc.fascinated.monitor.mcp.support.McpAuth;
import cc.fascinated.monitor.mcp.support.McpJson;
import cc.fascinated.monitor.mcp.support.RequiresScope;
import cc.fascinated.monitor.user.UserRow;
import cc.fascinated.monitor.user.token.ApiTokenScope;
import io.modelcontextprotocol.common.McpTransportContext;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

import java.util.List;

/** MCP tool that replaces which servers an alert group covers. */
@Component
public class SetAlertGroupServersTool {
    private final McpAuth auth;
    private final AlertGroupService groupService;

    public SetAlertGroupServersTool(McpAuth auth, AlertGroupService groupService) {
        this.auth = auth;
        this.groupService = groupService;
    }

    /** Sets the group's servers and closes the alerts of servers that were removed. */
    @RequiresScope(ApiTokenScope.ALERTS_WRITE)
    @McpTool(name = "set_alert_group_servers", description = """
            Adds and/or removes servers from an alert group. Servers in the group are checked against all of its \
            rules; removing a server from a group is how to exclude it from those alerts, and closes its open \
            alerts there. Adding a server that is already in the group, or removing one that is not, does nothing. \
            A removed server is not added back by autoAddServers; that only applies to newly added servers. \
            Returns the updated group as list_alert_groups shows it.""")
    public String setAlertGroupServers(
            McpTransportContext context,
            @McpToolParam(description = "Group id from list_alert_groups") long groupId,
            @McpToolParam(description = "Server ids to add, from list_servers", required = false) List<Long> add,
            @McpToolParam(description = "Server ids to remove", required = false) List<Long> remove
    ) {
        UserRow user = this.auth.require(context, ApiTokenScope.ALERTS_WRITE);
        if ((add == null || add.isEmpty()) && (remove == null || remove.isEmpty())) {
            throw new BadRequestException("Pass at least one server id in add or remove");
        }
        if (add != null && remove != null && add.stream().anyMatch(remove::contains)) {
            throw new BadRequestException("A server cannot be in both add and remove");
        }
        return McpJson.write(this.groupService.changeServers(user, groupId,
                add == null ? List.of() : add, remove == null ? List.of() : remove));
    }
}
