package cc.fascinated.monitor.admin;

import cc.fascinated.monitor.auth.AuthenticatedAdmin;
import cc.fascinated.monitor.metrics.shared.domain.MetricQueryWindow;
import cc.fascinated.monitor.metrics.shared.response.MetricsResponse;
import cc.fascinated.monitor.user.UserRow;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Admin metrics endpoint: the platform's own metrics for a time window. */
@RestController
@RequestMapping(value = "/v1/admin/metrics")
public class AdminController {
    private final AdminMetricsService adminMetricsService;

    public AdminController(AdminMetricsService adminMetricsService) {
        this.adminMetricsService = adminMetricsService;
    }

    /** The platform metrics over the requested window. */
    @GetMapping
    public MetricsResponse getMetrics(
            @AuthenticatedAdmin UserRow admin,
            @RequestParam long from,
            @RequestParam long to
    ) {
        return this.adminMetricsService.getMetrics(MetricQueryWindow.parse(from, to));
    }
}
