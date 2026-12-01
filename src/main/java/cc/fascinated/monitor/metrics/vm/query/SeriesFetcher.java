package cc.fascinated.monitor.metrics.vm.query;

import cc.fascinated.monitor.alert.model.SeriesKeys;
import cc.fascinated.monitor.metrics.vm.query.VictoriaMetricsQuery;
import cc.fascinated.monitor.metrics.vm.query.VictoriaMetricsQueryClient;
import cc.fascinated.monitor.metrics.vm.query.VmTimeSeries;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Runs a range query and bounds the result for consumers that render or summarise individual series: ordered by
 * series identity so repeated calls agree, and capped so a metric with many label sets stays small.
 */
@Component
public class SeriesFetcher {
    private final VictoriaMetricsQueryClient queryClient;

    public SeriesFetcher(VictoriaMetricsQueryClient queryClient) {
        this.queryClient = queryClient;
    }

    /**
     * @param series    at most {@code maxSeries} series in identity order
     * @param truncated whether more series matched than were kept
     */
    public record Result(List<VmTimeSeries> series, boolean truncated) {}

    /** Fetches the query's series, sorted and capped, reporting whether any were dropped. */
    public Result fetch(VictoriaMetricsQuery query, int maxSeries) {
        List<VmTimeSeries> all = new ArrayList<>(this.queryClient.execute(query).timeSeries());
        all.sort(Comparator.comparing(series -> SeriesKeys.keyOf(SeriesKeys.seriesLabels(series.labels()))));
        return new Result(List.copyOf(all.subList(0, Math.min(maxSeries, all.size()))), all.size() > maxSeries);
    }
}
