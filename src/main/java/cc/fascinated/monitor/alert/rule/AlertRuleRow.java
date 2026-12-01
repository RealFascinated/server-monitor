package cc.fascinated.monitor.alert.rule;

import cc.fascinated.monitor.alert.model.RuleSpec;
import cc.fascinated.monitor.metrics.shared.domain.AlertOperator;
import cc.fascinated.monitor.metrics.shared.domain.AlertSeverity;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.jetbrains.annotations.Nullable;

import java.time.Instant;
import java.util.Map;

/** Persisted alert rule: its metric, comparison, window, severity and repeat settings. */
@Entity
@Table(name = "alert_rules")
@NoArgsConstructor
@Getter
@Setter
public class AlertRuleRow {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Setter(AccessLevel.NONE)
    private Long id;

    @Column(name = "user_id", nullable = false)
    @Setter(AccessLevel.NONE)
    private Long userId;

    @Column(name = "group_id", nullable = false)
    @Setter(AccessLevel.NONE)
    private Long groupId;

    @Nullable
    @Column(name = "name")
    private String name;

    @Column(name = "metric", nullable = false)
    private String metric;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "label_filter", nullable = false, columnDefinition = "jsonb")
    private Map<String, String> labelFilter;

    @Enumerated(EnumType.STRING)
    @Column(name = "operator", nullable = false)
    private AlertOperator operator;

    @Column(name = "threshold", nullable = false)
    private double threshold;

    @Nullable
    @Column(name = "recovery_threshold")
    private Double recoveryThreshold;

    @Column(name = "window_seconds", nullable = false)
    private int windowSeconds;

    @Enumerated(EnumType.STRING)
    @Column(name = "severity", nullable = false)
    private AlertSeverity severity;

    @Nullable
    @Column(name = "repeat_interval_seconds")
    private Integer repeatIntervalSeconds;

    @Column(name = "enabled", nullable = false)
    private boolean enabled;

    @Column(name = "created_at", nullable = false)
    @Setter(AccessLevel.NONE)
    private Instant createdAt;

    /** The editable fields as one value. */
    public AlertRuleDefinition definition() {
        return new AlertRuleDefinition(this.name,
                new AlertRuleDefinition.Evaluation(this.metric, this.labelFilter == null ? Map.of() : Map.copyOf(this.labelFilter),
                        new RuleSpec(this.operator, this.threshold, this.recoveryThreshold, this.windowSeconds)),
                this.severity, this.repeatIntervalSeconds, this.enabled);
    }

    /** Overwrites every editable field with the definition's. */
    public void apply(AlertRuleDefinition definition) {
        this.name = definition.name();
        this.metric = definition.metric();
        this.labelFilter = definition.labelFilter();
        this.operator = definition.spec().operator();
        this.threshold = definition.spec().threshold();
        this.recoveryThreshold = definition.spec().recoveryThreshold();
        this.windowSeconds = definition.spec().windowSeconds();
        this.severity = definition.severity();
        this.repeatIntervalSeconds = definition.repeatIntervalSeconds();
        this.enabled = definition.enabled();
    }

    public AlertRuleRow(long userId, long groupId, Instant createdAt) {
        this.userId = userId;
        this.groupId = groupId;
        this.createdAt = createdAt;
    }
}
