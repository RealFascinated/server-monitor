package cc.fascinated.monitor.metrics.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Enables Spring's scheduler, which the metrics push jobs run on. */
@Configuration
@EnableScheduling
public class MetricsSchedulingConfig {
}
