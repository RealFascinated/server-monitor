package cc.fascinated.monitor.metrics.vm.query;

import java.util.List;
import java.util.Map;

/** A metric series as VictoriaMetrics returned it: its labels and its samples. */
public record VmTimeSeries(Map<String, String> labels, List<VmSample> samples) {}
