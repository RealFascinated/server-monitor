package cc.fascinated.monitor.mcp.tool;

import cc.fascinated.monitor.common.web.Pagination;
import cc.fascinated.monitor.mcp.support.McpAuth;
import cc.fascinated.monitor.mcp.support.McpJson;
import cc.fascinated.monitor.mcp.support.RequiresScope;
import cc.fascinated.monitor.server.ServerService;
import cc.fascinated.monitor.server.incident.IncidentResponse;
import cc.fascinated.monitor.user.UserRow;
import cc.fascinated.monitor.user.token.ApiTokenScope;
import io.modelcontextprotocol.common.McpTransportContext;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

/** MCP tool that lists a server's outage history. */
@Component
public class ListServerIncidentsTool {
    private final McpAuth auth;
    private final ServerService serverService;

    public ListServerIncidentsTool(McpAuth auth, ServerService serverService) {
        this.auth = auth;
        this.serverService = serverService;
    }

    /** One page of the server's incidents, newest first. */
    @RequiresScope(ApiTokenScope.SERVERS_READ)
    @McpTool(name = "list_server_incidents", description = """
            Lists a server's outages, newest first: each incident is a period when the server stopped sending \
            heartbeats long enough to be marked OFFLINE, with startedAt and resolvedAt (absent while it is still \
            down). Use it for "when was this server down?" and post-mortems. Alerts that fired are in \
            list_alert_events instead. Returns a page: items, totalItems, itemsPerPage, totalPages.""")
    public String listServerIncidents(
            McpTransportContext context,
            @McpToolParam(description = "Server id from list_servers") long serverId,
            @McpToolParam(description = "Page number, starting at 1 (default 1)", required = false) Integer page,
            @McpToolParam(description = "Items per page, 1-" + Pagination.MAX_PAGE_SIZE + " (default " + Pagination.DEFAULT_PAGE_SIZE + ")", required = false) Integer count
    ) {
        UserRow user = this.auth.require(context, ApiTokenScope.SERVERS_READ);
        return McpJson.write(this.serverService.listIncidents(user, serverId, page == null ? 1 : page,
                count == null ? Pagination.DEFAULT_PAGE_SIZE : count));
    }
}
