package cc.fascinated.monitor.alert.rule;

import cc.fascinated.monitor.alert.model.MonitorAlertProperties;
import cc.fascinated.monitor.common.client.MonitorServerProperties;
import cc.fascinated.monitor.metrics.config.MonitorMetricsProperties;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Component;

/**
 * Fails startup when the timing settings that alerting depends on contradict each other: a server must be
 * judged offline after at least one refresh pass, and an offline server's alert state must outlive that
 * judgement or the staleness sweep would close it as "series gone".
 */
@Component
public class AlertTimingValidator {
    private final MonitorAlertProperties alertProperties;
    private final MonitorServerProperties serverProperties;
    private final MonitorMetricsProperties metricsProperties;

    public AlertTimingValidator(MonitorAlertProperties alertProperties, MonitorServerProperties serverProperties,
                                MonitorMetricsProperties metricsProperties) {
        this.alertProperties = alertProperties;
        this.serverProperties = serverProperties;
        this.metricsProperties = metricsProperties;
    }

    @PostConstruct
    void validate() {
        boolean ordered = this.metricsProperties.getRefreshInterval().compareTo(this.serverProperties.getOfflineThreshold()) < 0
                && this.serverProperties.getOfflineThreshold().compareTo(this.alertProperties.getStateTtl()) < 0;
        if (!ordered) {
            throw new IllegalStateException(
                    "Expected monitor.metrics.refresh-interval (%s) < monitor.servers.offline-threshold (%s) < monitor.alerts.state-ttl (%s)"
                            .formatted(this.metricsProperties.getRefreshInterval(), this.serverProperties.getOfflineThreshold(),
                                    this.alertProperties.getStateTtl()));
        }
    }
}
