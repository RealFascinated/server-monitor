package cc.fascinated.monitor.agent;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/** Where the agent's GitHub releases are read from, and how long that lookup is cached. */
@Getter
@Setter
@ConfigurationProperties(prefix = "monitor.agent")
public class AgentUpdateProperties {
    private String githubOwner = "RealFascinated";
    private String githubRepo = "server-monitor";
    private String tagPrefix = "agent/v";
    private Duration releaseCacheTtl = Duration.ofMinutes(5);
}
