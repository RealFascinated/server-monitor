package cc.fascinated.monitor.common.mail;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** SMTP server and sender address used for outgoing mail. */
@Getter
@Setter
@ConfigurationProperties(prefix = "monitor.mail")
public class MonitorMailProperties {
    private boolean enabled = false;
    private String host = "localhost";
    private int port = 1025;
    private String username = "";
    private String password = "";
    private boolean tls = false;
    private boolean ssl = false;
    private String from = "Monitor <noreply@localhost>";
}
