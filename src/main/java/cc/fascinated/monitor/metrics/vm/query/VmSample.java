package cc.fascinated.monitor.metrics.vm.query;

import java.time.Instant;

/** One sample of a series: when it was taken and its value. */
public record VmSample(Instant timestamp, double value) {}
