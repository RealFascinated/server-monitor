package cc.fascinated.monitor.common.security;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Top-level settings: the website URL links point at and the secret used to encrypt stored tokens. */
@Getter
@Setter
@ConfigurationProperties(prefix = "monitor")
public class MonitorProperties {
    private String websiteUrl = "http://localhost:5173";
    private String encryptionSecret = "";
}
