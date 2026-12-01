package cc.fascinated.monitor.common.client;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** MaxMind licence and local database directory used for IP geolocation. */
@Getter
@Setter
@ConfigurationProperties(prefix = "monitor.maxmind")
public class MonitorMaxMindProperties {
    private String license = "";
    private String databaseDir = "work/geoip";
}
