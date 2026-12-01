package cc.fascinated.monitor.server;

import cc.fascinated.monitor.auth.AuthenticatedUser;
import cc.fascinated.monitor.metrics.shared.domain.MetricQueryWindow;
import cc.fascinated.monitor.metrics.shared.response.ServerMetricsResponse;
import cc.fascinated.monitor.user.UserRow;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** The signed-in user's view of their servers: the list they can see and each one's dashboard metrics. */
@RestController
@RequestMapping(value = "/v1/user/servers")
public class UserServerController {
    private final ServerService serverService;

    /**
     * Creates the controller around the server service.
     */
    public UserServerController(ServerService serverService) {
        this.serverService = serverService;
    }

    /** Servers the user can see. */
    @GetMapping
    public List<ServerResponse> listServers(@AuthenticatedUser UserRow user) {
        return this.serverService.listServers(user);
    }

    /** Dashboard metrics for one server over the requested window. */
    @GetMapping(value = "/{serverId}/metrics")
    public ServerMetricsResponse getServerMetrics(
            @AuthenticatedUser UserRow user,
            @PathVariable long serverId,
            @RequestParam long from,
            @RequestParam long to
    ) {
        return this.serverService.getServerMetrics(
                user,
                serverId,
                MetricQueryWindow.parse(from, to)
        );
    }
}
