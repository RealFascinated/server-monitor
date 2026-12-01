package cc.fascinated.monitor.metrics.server.catalog;

import cc.fascinated.monitor.common.util.CaseUtils;
import cc.fascinated.monitor.metrics.server.series.AgentSeries;
import cc.fascinated.monitor.metrics.server.series.CpuCoreSeries;
import cc.fascinated.monitor.metrics.server.series.DiskSeries;
import cc.fascinated.monitor.metrics.server.series.DockerSeries;
import cc.fascinated.monitor.metrics.server.series.GpuSeries;
import cc.fascinated.monitor.metrics.server.series.HostSeries;
import cc.fascinated.monitor.metrics.server.series.MdArraySeries;
import cc.fascinated.monitor.metrics.server.series.NetworkSeries;
import cc.fascinated.monitor.metrics.server.series.PsiSeries;
import cc.fascinated.monitor.metrics.server.series.ServerStatusSeries;
import cc.fascinated.monitor.metrics.server.series.SmartSeries;
import cc.fascinated.monitor.metrics.server.series.TcpConnectionSeries;
import cc.fascinated.monitor.metrics.server.series.TemperatureSeries;
import cc.fascinated.monitor.metrics.server.model.VmGaugeSeries;
import cc.fascinated.monitor.metrics.server.series.ZfsArcSeries;
import cc.fascinated.monitor.metrics.server.series.ZfsPoolSeries;
import cc.fascinated.monitor.metrics.vm.query.Promql;
import cc.fascinated.monitor.metrics.shared.domain.AlertInfo;
import cc.fascinated.monitor.metrics.shared.domain.AlertOperator;
import cc.fascinated.monitor.metrics.shared.domain.AlertUnit;
import cc.fascinated.monitor.metrics.server.model.MetricFamily;
import cc.fascinated.monitor.metrics.server.model.VmMetricFamily;
import lombok.experimental.UtilityClass;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Lookup table from metric name to its family, labels and alert metadata, built once at startup. */
@UtilityClass
public class VmMetricCatalog {
	private static final VmMetricFamily[] ALL_FAMILIES = concatFamilies();
	private static final Map<String, MetricFamily> FAMILY_BY_METRIC = buildFamilyByMetric();
	private static final Map<String, String> FIELD_BY_METRIC = buildFieldByMetric();
	private static final List<String> ALL_GAUGE_NAMES = buildAllGaugeNames();
	private static final Map<String, VmGaugeSeries> ALERTABLE_BY_METRIC = buildAlertable();

	/** Family a metric name belongs to, or null when the name is not catalogued. */
	public static MetricFamily familyOf(String metricName) {
		return FAMILY_BY_METRIC.get(metricName);
	}

	/** Series users can alert on, keyed by metric name. */
	public static Map<String, VmGaugeSeries> alertable() {
		return ALERTABLE_BY_METRIC;
	}

	/** Alert metadata for a metric name; falls back to the raw name for a series that is no longer alertable. */
	public static AlertInfo alertInfoOf(String metricName) {
		VmGaugeSeries series = ALERTABLE_BY_METRIC.get(metricName);
		AlertInfo info = series == null ? null : series.alertInfo();
		return info != null ? info : AlertInfo.of(metricName, AlertUnit.NONE, AlertOperator.MORE_THAN, 0);
	}

	/** Labels that distinguish one series of this metric within a server; empty when it has none. */
	public static List<String> identityLabelsOf(String metricName) {
		MetricFamily family = FAMILY_BY_METRIC.get(metricName);
		return family == null ? List.of() : List.of(family.identityLabels());
	}

	/** Ingest payload field that carries this metric, so agent JSON can be decoded into gauge names. */
	public static String fieldName(String metricName) {
		return FIELD_BY_METRIC.get(metricName);
	}

	/** Every catalogued gauge name, the set used to validate and advertise queryable metrics. */
	public static List<String> allGaugeNames() {
		return ALL_GAUGE_NAMES;
	}

	/**
	 * Everything a server reported except what the per-server dashboard never serves: the agent's own
	 * metrics (admin fleet view only) and the status flag. Selecting by server and excluding by name
	 * keeps this one index lookup and a short query, where listing every catalog name makes the query
	 * grow with each metric added. Series outside the catalog are dropped when the response is assembled.
	 */
	public static String selectorForServer(long serverId) {
		return Promql.serverSelector(serverId,
				AgentSeries.METRIC_NAME_PREFIX + ".*|" + ServerStatusSeries.UP.metricName());
	}

	/** PromQL giving the average up ratio over the last 30 days as a percentage, across the given servers. */
	public static String uptimePromql(Collection<Long> serverIds) {
		return "avg_over_time(%s{server_id=~\"%s\"}[30d]) * 100".formatted(
				ServerStatusSeries.UP.metricName(),
				Promql.serverIdsRegex(serverIds)
		);
	}

	private static VmMetricFamily[] concatFamilies() {
		VmMetricFamily[][] families = {
				HostSeries.values(),
				PsiSeries.values(),
				CpuCoreSeries.values(),
				DiskSeries.values(),
				NetworkSeries.values(),
				GpuSeries.values(),
				DockerSeries.values(),
				TemperatureSeries.values(),
				ZfsArcSeries.values(),
				ZfsPoolSeries.values(),
				MdArraySeries.values(),
				TcpConnectionSeries.values(),
				SmartSeries.values()
		};
		return Arrays.stream(families).flatMap(Arrays::stream).toArray(VmMetricFamily[]::new);
	}

	private static Map<String, MetricFamily> buildFamilyByMetric() {
		Map<String, MetricFamily> map = new HashMap<>();
		for (VmMetricFamily metric : ALL_FAMILIES) {
			map.put(metric.metricName(), metric.metricFamily());
		}
		return Map.copyOf(map);
	}

	private static Map<String, String> buildFieldByMetric() {
		Map<String, String> map = new HashMap<>();
		for (VmMetricFamily metric : ALL_FAMILIES) {
			String withoutPrefix = metric.metricName().substring(metric.metricPrefix().length());
			map.put(metric.metricName(), CaseUtils.toCamelCase(withoutPrefix));
		}
		return Map.copyOf(map);
	}

	private static Map<String, VmGaugeSeries> buildAlertable() {
		Map<String, VmGaugeSeries> map = new HashMap<>();
		for (VmGaugeSeries series : ALL_FAMILIES) {
			if (series.alertInfo() != null) {
				map.put(series.metricName(), series);
			}
		}
		for (VmGaugeSeries series : ServerStatusSeries.values()) {
			if (series.alertInfo() != null) {
				map.put(series.metricName(), series);
			}
		}
		return Map.copyOf(map);
	}

	private static List<String> buildAllGaugeNames() {
		List<String> names = new ArrayList<>(ALL_FAMILIES.length);
		for (VmMetricFamily metric : ALL_FAMILIES) {
			names.add(metric.metricName());
		}
		return List.copyOf(names);
	}
}
