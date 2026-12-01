package cc.fascinated.monitor.metrics.server.catalog;

import cc.fascinated.monitor.metrics.server.model.VmMetricFamily;
import cc.fascinated.monitor.metrics.server.series.AgentSeries;
import cc.fascinated.monitor.metrics.server.series.CpuCoreSeries;
import cc.fascinated.monitor.metrics.server.series.DiskSeries;
import cc.fascinated.monitor.metrics.server.series.DockerSeries;
import cc.fascinated.monitor.metrics.server.series.GpuSeries;
import cc.fascinated.monitor.metrics.server.series.HostSeries;
import cc.fascinated.monitor.metrics.server.series.MdArraySeries;
import cc.fascinated.monitor.metrics.server.series.NetworkSeries;
import cc.fascinated.monitor.metrics.server.series.PsiSeries;
import cc.fascinated.monitor.metrics.server.series.SmartSeries;
import cc.fascinated.monitor.metrics.server.series.TcpConnectionSeries;
import cc.fascinated.monitor.metrics.server.series.TemperatureSeries;
import cc.fascinated.monitor.metrics.server.series.ZfsArcSeries;
import cc.fascinated.monitor.metrics.server.series.ZfsPoolSeries;
import cc.fascinated.monitor.metrics.vm.write.MetricWriteContext;
import cc.fascinated.monitor.server.ingest.IngestServerMetrics;
import lombok.experimental.UtilityClass;
import org.jspecify.annotations.Nullable;

import java.util.Arrays;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;

/**
 * The one list of every series family a server reports. The catalog reads the series from it and ingest
 * writes them through it, so a new family is one enum plus one line here.
 */
@UtilityClass
public class ServerSeriesRegistry {
	/**
	 * One family: the series the catalog exposes (empty for families that stay out of it) and how to
	 * write them from an agent report.
	 */
	private record Group(VmMetricFamily[] catalogued, BiConsumer<MetricWriteContext, IngestServerMetrics> writer) {
		/** A family written once per report from a part of it that may be absent. */
		static <T> Group single(VmMetricFamily[] series, Function<IngestServerMetrics, @Nullable T> item,
								BiConsumer<MetricWriteContext, T> write) {
			return new Group(series, (context, metrics) -> {
				T value = item.apply(metrics);
				if (value != null) {
					write.accept(context, value);
				}
			});
		}

		/** A family written once per entry of a list the agent may omit. */
		static <T> Group each(VmMetricFamily[] series, Function<IngestServerMetrics, @Nullable List<T>> items,
							  BiConsumer<MetricWriteContext, T> write) {
			return new Group(series, (context, metrics) -> {
				List<T> values = items.apply(metrics);
				if (values != null) {
					values.forEach(value -> write.accept(context, value));
				}
			});
		}
	}

	private static final List<Group> GROUPS = List.of(
			new Group(HostSeries.values(),
					(context, metrics) -> HostSeries.write(context, metrics.serverMetrics(), metrics.serverDetails())),
			Group.single(PsiSeries.values(), IngestServerMetrics::psiMetrics, PsiSeries::write),
			Group.each(CpuCoreSeries.values(), metrics -> metrics.serverMetrics().cpuCoreMetrics(), CpuCoreSeries::write),
			Group.each(DiskSeries.values(), IngestServerMetrics::diskMetrics, DiskSeries::write),
			Group.each(NetworkSeries.values(), IngestServerMetrics::interfaceMetrics, NetworkSeries::write),
			Group.each(GpuSeries.values(), IngestServerMetrics::gpuMetrics, GpuSeries::write),
			Group.each(DockerSeries.values(), IngestServerMetrics::dockerContainers, DockerSeries::write),
			Group.each(TemperatureSeries.values(), metrics -> metrics.serverMetrics().temperatureMetrics(),
					TemperatureSeries::write),
			Group.single(ZfsArcSeries.values(), IngestServerMetrics::zfsArcMetrics, ZfsArcSeries::write),
			Group.each(ZfsPoolSeries.values(), IngestServerMetrics::zfsPoolMetrics, ZfsPoolSeries::write),
			Group.each(MdArraySeries.values(), IngestServerMetrics::mdArrayMetrics, MdArraySeries::write),
			Group.each(TcpConnectionSeries.values(), IngestServerMetrics::tcpConnectionMetrics, TcpConnectionSeries::write),
			Group.each(SmartSeries.values(), IngestServerMetrics::smartMetrics, SmartSeries::write),
			// stored per server but served only through the admin fleet view, so not in the catalog
			Group.single(new VmMetricFamily[0], IngestServerMetrics::agentMetrics, AgentSeries::write)
	);

	/** Every catalogued series across all families, in registry order. */
	public static VmMetricFamily[] cataloguedSeries() {
		return GROUPS.stream()
				.flatMap(group -> Arrays.stream(group.catalogued()))
				.toArray(VmMetricFamily[]::new);
	}

	/** Writes every series of one agent report into the context. */
	public static void write(MetricWriteContext context, IngestServerMetrics metrics) {
		for (Group group : GROUPS) {
			group.writer().accept(context, metrics);
		}
	}
}
