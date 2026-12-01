package cc.fascinated.monitor.metrics.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/** Settings for the platform's own metrics push, such as its cadence and retained history. */
@Getter
@Setter
@ConfigurationProperties(prefix = "monitor.metrics")
public class MonitorMetricsProperties {
    private boolean enabled = true;
    private Duration refreshInterval = Duration.ofSeconds(30);
}
