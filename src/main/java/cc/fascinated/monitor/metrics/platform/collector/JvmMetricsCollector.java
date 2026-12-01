package cc.fascinated.monitor.metrics.platform.collector;

import cc.fascinated.monitor.metrics.platform.catalog.PlatformMetricFamily;
import cc.fascinated.monitor.metrics.vm.write.PrometheusWriteContext;
import com.sun.management.OperatingSystemMXBean;
import com.sun.management.UnixOperatingSystemMXBean;
import org.springframework.stereotype.Component;

import java.lang.management.ManagementFactory;
import java.lang.management.MemoryMXBean;
import java.lang.management.ThreadMXBean;
import java.util.OptionalLong;

/** Collects JVM and host-process metrics for the admin view. */
@Component
public class JvmMetricsCollector implements PlatformMetricsCollector {

    /** Writes the current JVM memory, thread, CPU and uptime gauges. */
    @Override
    public void write(PrometheusWriteContext ctx) {
        MemoryMXBean memory = ManagementFactory.getMemoryMXBean();
        ThreadMXBean threads = ManagementFactory.getThreadMXBean();

        ctx.gauge(PlatformMetricFamily.JVM_HEAP_USED_BYTES.metricName(), memory.getHeapMemoryUsage().getUsed());
        ctx.gauge(PlatformMetricFamily.JVM_HEAP_MAX_BYTES.metricName(), memory.getHeapMemoryUsage().getMax());
        ctx.gauge(PlatformMetricFamily.JVM_NONHEAP_USED_BYTES.metricName(), memory.getNonHeapMemoryUsage().getUsed());
        ctx.gauge(PlatformMetricFamily.JVM_THREAD_COUNT.metricName(), threads.getThreadCount());
        ctx.gauge(PlatformMetricFamily.JVM_UPTIME_SECONDS.metricName(), ManagementFactory.getRuntimeMXBean().getUptime() / 1000.0);

        var osBean = ManagementFactory.getOperatingSystemMXBean();
        if (osBean instanceof OperatingSystemMXBean sunOs) {
            double cpuLoad = sunOs.getProcessCpuLoad();
            if (cpuLoad >= 0) {
                ctx.gauge(PlatformMetricFamily.JVM_PROCESS_CPU_LOAD.metricName(), cpuLoad);
            }
        }
        if (osBean instanceof UnixOperatingSystemMXBean unixOs) {
            residentSetSizeBytes(unixOs).ifPresent(
                    rss -> ctx.gauge(PlatformMetricFamily.JVM_PROCESS_RSS_BYTES.metricName(), rss)
            );
        }
    }

    /**
     * No supported MXBean interface exposes process RSS, so the Linux implementation's method is looked up
     * reflectively. When it is unavailable the sample is skipped instead of being recorded as a fake value.
     *
     * @return the resident set size in bytes, or empty when the platform does not expose it
     */
    private static OptionalLong residentSetSizeBytes(UnixOperatingSystemMXBean unixOs) {
        try {
            var method = unixOs.getClass().getMethod("getResidentSetSize");
            return OptionalLong.of(((Number) method.invoke(unixOs)).longValue());
        } catch (ReflectiveOperationException ex) {
            return OptionalLong.empty();
        }
    }
}
