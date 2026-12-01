package cc.fascinated.monitor.mcp.tool;

import cc.fascinated.monitor.alert.destination.AlertDestinationResponse;
import cc.fascinated.monitor.alert.destination.AlertDestinationService;
import cc.fascinated.monitor.mcp.support.McpAuth;
import cc.fascinated.monitor.mcp.support.McpJson;
import cc.fascinated.monitor.mcp.support.RequiresScope;
import cc.fascinated.monitor.user.UserRow;
import cc.fascinated.monitor.user.token.ApiTokenScope;
import io.modelcontextprotocol.common.McpTransportContext;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.stereotype.Component;

import java.util.List;

/** MCP tool that lists where alerts are delivered. */
@Component
public class ListAlertDestinationsTool {
    private final McpAuth auth;
    private final AlertDestinationService destinationService;

    public ListAlertDestinationsTool(McpAuth auth, AlertDestinationService destinationService) {
        this.auth = auth;
        this.destinationService = destinationService;
    }

    /** Lists the user's destinations with their targets masked. */
    @RequiresScope(ApiTokenScope.ALERTS_READ)
    @McpTool(name = "list_alert_destinations", description = """
            Lists where alerts are delivered: id, name, type (DISCORD_WEBHOOK), maskedUrl (the secret part is \
            hidden) and groupCount, how many alert groups use it. Each group notifies all of its destinations (see \
            destinations in list_alert_groups); a group without any notifies nobody. Destinations are created and \
            changed in the dashboard only.""")
    public String listAlertDestinations(McpTransportContext context) {
        UserRow user = this.auth.require(context, ApiTokenScope.ALERTS_READ);
        return McpJson.write(this.destinationService.list(user));
    }
}
