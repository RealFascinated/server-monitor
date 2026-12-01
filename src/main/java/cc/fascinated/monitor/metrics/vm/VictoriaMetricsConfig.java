package cc.fascinated.monitor.metrics.vm;

import cc.fascinated.monitor.metrics.vm.query.VictoriaMetricsProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/** Registers the VictoriaMetrics connection properties with Spring. */
@Configuration
@EnableConfigurationProperties(VictoriaMetricsProperties.class)
public class VictoriaMetricsConfig {
}
