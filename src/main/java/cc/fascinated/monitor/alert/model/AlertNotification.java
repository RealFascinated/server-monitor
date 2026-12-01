package cc.fascinated.monitor.alert.destination;

import cc.fascinated.monitor.alert.model.AlertTransition;
import cc.fascinated.monitor.metrics.shared.domain.AlertOperator;
import cc.fascinated.monitor.metrics.shared.domain.AlertSeverity;
import cc.fascinated.monitor.metrics.shared.domain.AlertUnit;
import cc.fascinated.monitor.metrics.shared.domain.TemperatureUnit;
import org.jetbrains.annotations.Nullable;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;

/** One alert as delivered to a destination, with what the message needs to render it. */
public record AlertNotification(
        long ruleId,
        @Nullable String ruleName,
        long serverId,
        String serverName,
        String serverUrl,
        String metric,
        String metricLabel,
        Map<String, String> labels,
        AlertOperator operator,
        double threshold,
        double value,
        AlertUnit unit,
        TemperatureUnit temperatureUnit,
        AlertSeverity severity,
        AlertTransition transition,
        int windowSeconds,
        @Nullable Duration firedFor,
        Instant occurredAt
) {

    /** A made-up CPU alert, for checking that a destination can receive messages. */
    public static AlertNotification sample(String serverUrl) {
        return new AlertNotification(0, "Test alert", 0, "Test server", serverUrl, "cpu_usage", "CPU usage", Map.of(),
                AlertOperator.MORE_THAN, 90, 96.55, AlertUnit.PERCENT, TemperatureUnit.CELSIUS, AlertSeverity.WARNING,
                AlertTransition.FIRING, 300, null, Instant.now());
    }
}
