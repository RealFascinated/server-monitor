package cc.fascinated.monitor.mcp.tool;

import cc.fascinated.monitor.alert.event.AlertHistoryService;
import cc.fascinated.monitor.mcp.dto.McpAck;
import cc.fascinated.monitor.mcp.support.McpAuth;
import cc.fascinated.monitor.mcp.support.McpJson;
import cc.fascinated.monitor.mcp.support.RequiresScope;
import cc.fascinated.monitor.user.UserRow;
import cc.fascinated.monitor.user.token.ApiTokenScope;
import io.modelcontextprotocol.common.McpTransportContext;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

/** MCP tool that silences or unsilences a firing alert. */
@Component
public class SetAlertEventSilencedTool {
    private final McpAuth auth;
    private final AlertHistoryService historyService;

    public SetAlertEventSilencedTool(McpAuth auth, AlertHistoryService historyService) {
        this.auth = auth;
        this.historyService = historyService;
    }

    /** Sets the silenced flag on one event the token's user owns. */
    @RequiresScope(ApiTokenScope.ALERTS_WRITE)
    @McpTool(name = "set_alert_event_silenced", description = """
            Silences or unsilences a firing alert event, i.e. acknowledges it. A silenced alert sends no \
            notifications (nor one when it resolves) and is not counted in firingCount, until its value gets worse \
            than it was when silenced; then it is unsilenced and notifies again. It stays open until it recovers. \
            Only works on events that are still firing (state=firing in list_alert_events); unsilencing an event \
            that is not silenced does nothing.""")
    public String setAlertEventSilenced(
            McpTransportContext context,
            @McpToolParam(description = "Event id from list_alert_events") long eventId,
            @McpToolParam(description = "true to silence, false to unsilence") boolean silenced
    ) {
        UserRow user = this.auth.require(context, ApiTokenScope.ALERTS_WRITE);
        this.historyService.setSilenced(user, eventId, silenced);
        return McpJson.write(new McpAck("Alert event %d %s".formatted(eventId, silenced ? "silenced" : "unsilenced")));
    }
}
