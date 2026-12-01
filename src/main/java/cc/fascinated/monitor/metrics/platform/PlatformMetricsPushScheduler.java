package cc.fascinated.monitor.metrics.platform;

import cc.fascinated.monitor.metrics.config.MonitorMetricsProperties;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Triggers a platform metrics push on the configured interval. */
@Component
public class PlatformMetricsPushScheduler {
    private final MonitorMetricsProperties monitorMetricsProperties;
    private final PlatformMetricsPusher platformMetricsPusher;

    public PlatformMetricsPushScheduler(MonitorMetricsProperties monitorMetricsProperties,
                                        PlatformMetricsPusher platformMetricsPusher) {
        this.monitorMetricsProperties = monitorMetricsProperties;
        this.platformMetricsPusher = platformMetricsPusher;
    }

    /** Pushes one round of platform metrics unless collection is disabled. */
    @Scheduled(fixedDelayString = "${monitor.metrics.refresh-interval}")
    public void push() {
        if (!this.monitorMetricsProperties.isEnabled()) {
            return;
        }
        this.platformMetricsPusher.push();
    }
}
