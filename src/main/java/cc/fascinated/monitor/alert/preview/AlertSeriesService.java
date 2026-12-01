package cc.fascinated.monitor.alert.preview;

import cc.fascinated.monitor.alert.model.SeriesKeys;
import cc.fascinated.monitor.alert.rule.AlertRuleValidator;
import cc.fascinated.monitor.metrics.server.catalog.VmMetricCatalog;
import cc.fascinated.monitor.metrics.vm.query.VictoriaMetricsQuery;
import cc.fascinated.monitor.metrics.vm.query.VictoriaMetricsQueryClient;
import cc.fascinated.monitor.metrics.vm.query.VmTimeSeries;
import cc.fascinated.monitor.server.ServerService;
import cc.fascinated.monitor.server.access.role.ServerPermission;
import cc.fascinated.monitor.user.UserRow;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Read-only helpers for the rule builder: the metric menu and the label sets a server is reporting. */
@Service
public class AlertSeriesService {
    private final VictoriaMetricsQueryClient queryClient;
    private final ServerService serverService;
    private final AlertRuleValidator validator;

    public AlertSeriesService(VictoriaMetricsQueryClient queryClient, ServerService serverService,
                              AlertRuleValidator validator) {
        this.queryClient = queryClient;
        this.serverService = serverService;
        this.validator = validator;
    }

    /** Every alertable metric, grouped and sorted for the rule editor. */
    public List<AlertMetricResponse> metrics() {
        return VmMetricCatalog.alertable().values().stream()
                .map(series -> AlertMetricResponse.from(series, series.alertInfo(), VmMetricCatalog.familyOf(series.metricName())))
                .sorted(Comparator.comparing(AlertMetricResponse::group).thenComparing(AlertMetricResponse::label))
                .toList();
    }

    /** Identity label sets seen for one metric on one server, so the rule editor can offer filters. */
    public AlertSeriesResponse series(UserRow user, long serverId, String metric) {
        this.serverService.requireServer(user, serverId, ServerPermission.VIEW_METRICS);
        this.validator.requireAlertable(metric);
        List<VmTimeSeries> series = this.queryClient.execute(
                VictoriaMetricsQuery.builder().metric(metric).serverId(serverId).build()).timeSeries();
        Set<Map<String, String>> labelSets = new LinkedHashSet<>();
        for (VmTimeSeries entry : series) {
            labelSets.add(SeriesKeys.identityLabels(metric, entry.labels()));
        }
        return new AlertSeriesResponse(labelSets.stream()
                .sorted(Comparator.comparing(set -> set.toString()))
                .toList());
    }
}
