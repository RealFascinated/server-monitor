package cc.fascinated.monitor.metrics.server.catalog;

import cc.fascinated.monitor.metrics.server.series.ServerStatusSeries;
import cc.fascinated.monitor.metrics.server.model.VmGaugeSeries;
import lombok.experimental.UtilityClass;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

/** Every gauge a server can report: the metric families plus the up/down status series. Wider than the alertable set. */
@UtilityClass
public class QueryableMetrics {
    private static final List<String> NAMES = Stream.concat(
            VmMetricCatalog.allGaugeNames().stream(),
            Arrays.stream(ServerStatusSeries.values()).map(VmGaugeSeries::metricName)
    ).toList();
    private static final Set<String> NAME_SET = Set.copyOf(NAMES);

    /** Every gauge name a client may query, including the up/down status series. */
    public static List<String> names() {
        return NAMES;
    }

    /** True when the name is a gauge the API can serve. */
    public static boolean contains(String metric) {
        return NAME_SET.contains(metric);
    }
}
