package cc.fascinated.monitor.alert.rule;

import cc.fascinated.monitor.metrics.shared.domain.AlertOperator;
import cc.fascinated.monitor.metrics.shared.domain.AlertSeverity;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/** A full rule definition; the constraints here are the single source of limits for REST and MCP. */
public record AlertRuleRequest(
        @NotNull(message = "Group is required")
        Long groupId,
        @Nullable
        @Size(max = AlertRuleRequest.MAX_NAME_LENGTH, message = "Name must be at most 100 characters")
        String name,
        @NotBlank(message = "Metric is required")
        String metric,
        @Nullable Map<String, String> labelFilter,
        @NotNull(message = "Operator is required")
        AlertOperator operator,
        @NotNull(message = "Threshold is required")
        Double threshold,
        @Nullable Double recoveryThreshold,
        @Nullable Integer windowSeconds,
        @NotNull(message = "Severity is required")
        AlertSeverity severity,
        @Nullable
        @Min(value = AlertRuleRequest.MIN_REPEAT_SECONDS, message = "Repeat interval must be between 60 seconds and 30 days")
        @Max(value = AlertRuleRequest.MAX_REPEAT_SECONDS, message = "Repeat interval must be between 60 seconds and 30 days")
        Integer repeatIntervalSeconds,
        @Nullable Boolean enabled
) {
    public static final int MAX_NAME_LENGTH = 100;
    public static final int MIN_REPEAT_SECONDS = 60;
    public static final int MAX_REPEAT_SECONDS = 30 * 24 * 3600;
}
