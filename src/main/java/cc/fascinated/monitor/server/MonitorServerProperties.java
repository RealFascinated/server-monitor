package cc.fascinated.monitor.common.client;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/** Server monitoring settings: the offline threshold and the connectivity probe. */
@Getter
@Setter
@ConfigurationProperties(prefix = "monitor.servers")
public class MonitorServerProperties {
    private Duration offlineThreshold = Duration.ofMinutes(2);
    private String connectivityProbeUrl = "https://connectivitycheck.gstatic.com/generate_204";
    private Duration connectivityTimeout = Duration.ofSeconds(5);
}
