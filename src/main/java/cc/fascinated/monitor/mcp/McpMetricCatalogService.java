package cc.fascinated.monitor.mcp;

import cc.fascinated.monitor.alert.model.SeriesKeys;
import cc.fascinated.monitor.common.exception.impl.BadRequestException;
import cc.fascinated.monitor.mcp.dto.McpMetricInfo;
import cc.fascinated.monitor.metrics.shared.domain.AlertInfo;
import cc.fascinated.monitor.metrics.server.model.MetricFamily;
import cc.fascinated.monitor.metrics.server.catalog.QueryableMetrics;
import cc.fascinated.monitor.metrics.server.catalog.VmMetricCatalog;
import cc.fascinated.monitor.metrics.server.model.VmGaugeSeries;
import cc.fascinated.monitor.metrics.server.model.MetricSection;
import cc.fascinated.monitor.metrics.vm.query.Promql;
import cc.fascinated.monitor.metrics.vm.query.VictoriaMetricsQuery;
import cc.fascinated.monitor.metrics.vm.query.VictoriaMetricsQueryClient;
import cc.fascinated.monitor.metrics.vm.query.VmTimeSeries;
import cc.fascinated.monitor.server.ServerService;
import cc.fascinated.monitor.server.access.role.ServerPermission;
import cc.fascinated.monitor.user.UserRow;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * The metric ids a client can query. This is wider than {@link VmMetricCatalog#alertable()}: every stored gauge is
 * queryable, but only some can be alerted on.
 */
@Service
public class McpMetricCatalogService {

    private final ServerService serverService;
    private final VictoriaMetricsQueryClient queryClient;

    public McpMetricCatalogService(ServerService serverService, VictoriaMetricsQueryClient queryClient) {
        this.serverService = serverService;
        this.queryClient = queryClient;
    }

    /** True when MCP queries may ask for this metric. */
    public static boolean isQueryable(String metric) {
        return QueryableMetrics.contains(metric);
    }

    /** Rejects a metric id no server reports, naming the tool that lists the valid ids. */
    public static void requireQueryable(String metric) {
        if (!isQueryable(metric)) {
            throw new BadRequestException("Unknown metric \"%s\". Use list_metrics to see valid metric ids"
                    .formatted(metric));
        }
    }

    /** Label keys a filter on {@code metric} may use. */
    public static List<String> labelKeysOf(String metric) {
        return VmMetricCatalog.identityLabelsOf(metric);
    }

    /** Dashboard group a metric belongs to, defaulting to host for metrics outside the catalog. */
    public static String groupOf(String metric) {
        MetricFamily family = VmMetricCatalog.familyOf(metric);
        return family == null ? MetricSection.HOST.jsonKey() : family.section().jsonKey();
    }

    /**
     * @param group    only metrics of this group (e.g. {@code containers}), or all
     * @param metrics  only these metric ids, or all
     * @param serverId only metrics this server reports now; needs VIEW_METRICS
     * @param includeSeries with a {@code serverId}, also the label sets it has for each metric. Off by default
     *                      because every label value of every group is a lot of output
     */
    public List<McpMetricInfo> list(UserRow user, @Nullable String group, @Nullable List<String> metrics,
                                    @Nullable Long serverId, boolean includeSeries) {
        if (group != null && !groups().contains(group)) {
            throw new BadRequestException("Unknown group \"%s\". Valid groups: %s"
                    .formatted(group, String.join(", ", groups())));
        }
        Set<String> wanted = metrics == null || metrics.isEmpty() ? null : Set.copyOf(metrics);
        if (wanted != null) {
            wanted.forEach(McpMetricCatalogService::requireQueryable);
        }
        Map<String, Set<Map<String, String>>> reported = null;
        if (serverId != null) {
            this.serverService.requireServer(user, serverId, ServerPermission.VIEW_METRICS);
            reported = reportedSeries(serverId);
        }
        List<McpMetricInfo> result = new ArrayList<>();
        for (String metric : QueryableMetrics.names()) {
            if (group != null && !group.equals(groupOf(metric))) {
                continue;
            }
            if (wanted != null && !wanted.contains(metric)) {
                continue;
            }
            if (reported != null && !reported.containsKey(metric)) {
                continue;
            }
            result.add(toInfo(metric, reported == null || !includeSeries ? null : reported.get(metric)));
        }
        result.sort(Comparator.comparing(McpMetricInfo::group).thenComparing(McpMetricInfo::metric));
        return result;
    }

    private static McpMetricInfo toInfo(String metric, @Nullable Set<Map<String, String>> series) {
        List<String> labelKeys = labelKeysOf(metric);
        VmGaugeSeries alertable = VmMetricCatalog.alertable().get(metric);
        AlertInfo info = alertable == null ? null : alertable.alertInfo();
        List<Map<String, String>> labelSets = series == null || labelKeys.isEmpty() ? null : series.stream()
                .sorted(Comparator.comparing(Object::toString))
                .toList();
        return new McpMetricInfo(metric, groupOf(metric), labelKeys, info != null,
                info == null ? null : info.label(), info == null ? null : info.unit(),
                info == null ? null : info.operator(), info == null ? null : info.threshold(), labelSets);
    }

    private static List<String> groups() {
        return Arrays.stream(MetricSection.values()).map(MetricSection::jsonKey).toList();
    }

    /** Metric name to the identity-label sets a server reports right now, in one VictoriaMetrics query. */
    private Map<String, Set<Map<String, String>>> reportedSeries(long serverId) {
        String selector = Promql.vectorSelectorRegex(QueryableMetrics.names(), Map.of(SeriesKeys.SERVER_ID, Long.toString(serverId)));
        List<VmTimeSeries> series = this.queryClient.execute(VictoriaMetricsQuery.builder().query(selector).build())
                .timeSeries();
        Map<String, Set<Map<String, String>>> byMetric = new TreeMap<>();
        for (VmTimeSeries entry : series) {
            String metric = entry.labels().get("__name__");
            if (metric == null) {
                continue;
            }
            byMetric.computeIfAbsent(metric, ignored -> new LinkedHashSet<>())
                    .add(SeriesKeys.identityLabels(metric, entry.labels()));
        }
        return byMetric;
    }
}
