package cc.fascinated.monitor.admin;

import cc.fascinated.monitor.metrics.platform.PlatformMetricsAssembler;
import cc.fascinated.monitor.metrics.platform.catalog.PlatformMetricFamily;
import cc.fascinated.monitor.metrics.shared.domain.MetricQueryWindow;
import cc.fascinated.monitor.metrics.shared.response.MetricsResponse;
import cc.fascinated.monitor.metrics.vm.assembler.MetricTimeGrid;
import cc.fascinated.monitor.metrics.vm.query.VictoriaMetricsQuery;
import cc.fascinated.monitor.metrics.vm.query.VictoriaMetricsQueryClient;
import cc.fascinated.monitor.metrics.vm.query.VmQueryResponse;
import cc.fascinated.monitor.metrics.vm.query.VmTimeSeries;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Assembles the platform's own metrics for the admin dashboard. */
@Service
public class AdminMetricsService {
    private final VictoriaMetricsQueryClient victoriaMetricsQueryClient;

    public AdminMetricsService(VictoriaMetricsQueryClient victoriaMetricsQueryClient) {
        this.victoriaMetricsQueryClient = victoriaMetricsQueryClient;
    }

    /** Queries and assembles the platform metrics for the window. */
    public MetricsResponse getMetrics(MetricQueryWindow window) {
        Map<PlatformMetricFamily, List<VmTimeSeries>> seriesByFamily = new EnumMap<>(PlatformMetricFamily.class);
        for (PlatformMetricFamily family : PlatformMetricFamily.values()) {
            List<VmTimeSeries> combined = new ArrayList<>();
            for (String promql : family.adminRangeQueries(window.span())) {
                combined.addAll(fetchRange(promql, window));
            }
            seriesByFamily.put(family, combined);
        }
        Map<String, Object> sections = PlatformMetricsAssembler.assembleSections(window, seriesByFamily);
        List<Long> timestamps = sections.isEmpty() ? null : MetricTimeGrid.from(window).timestamps();
        Long step = sections.isEmpty() ? null : window.stepSeconds();
        return new MetricsResponse(window.fromEpoch(), window.toEpoch(), step, timestamps, sections);
    }

    private List<VmTimeSeries> fetchRange(String promql, MetricQueryWindow window) {
        VmQueryResponse response = this.victoriaMetricsQueryClient.execute(VictoriaMetricsQuery.range(promql, window));
        return response.timeSeries();
    }
}
