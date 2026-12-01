package cc.fascinated.monitor.metrics.vm.query;

import cc.fascinated.monitor.metrics.shared.domain.MetricQueryWindow;
import lombok.Getter;
import lombok.experimental.Accessors;

import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** One query against VictoriaMetrics, either an instant lookup or a ranged series query. */
@Getter
@Accessors(fluent = true)
public final class VictoriaMetricsQuery {
    private final String promql;
    private final Instant from;
    private final Instant to;
    private final Duration step;
    private final Instant at;

    private VictoriaMetricsQuery(String promql, Instant from, Instant to, Duration step, Instant at) {
        this.promql = promql;
        this.from = from;
        this.to = to;
        this.step = step;
        this.at = at;
    }

    /** Starts building a query. */
    public static Builder builder() {
        return new Builder();
    }

    /** Wraps a PromQL expression in a range query over {@code window}. */
    public static VictoriaMetricsQuery range(String promql, MetricQueryWindow window) {
        return builder()
                .query(promql)
                .from(window.from())
                .to(window.to())
                .step(window.step())
                .build();
    }

    public boolean isRange() {
        return this.from != null && this.to != null;
    }

    /** Step formatted as VictoriaMetrics expects: whole hours or minutes when possible, seconds otherwise. */
    public String stepParam() {
        return formatStep(this.step);
    }

    static String formatStep(Duration duration) {
        long seconds = duration.getSeconds();
        if (seconds >= 3600 && seconds % 3600 == 0) {
            return (seconds / 3600) + "h";
        }
        if (seconds >= 60 && seconds % 60 == 0) {
            return (seconds / 60) + "m";
        }
        return seconds + "s";
    }

    /** Builds a query from a selection, a time range and a step, validating the combination when built. */
    public static final class Builder {
        private String rawQuery;
        private String metricName;
        private final Map<String, String> labels = new LinkedHashMap<>();
        private final Map<String, String> regexLabels = new LinkedHashMap<>();
        private Instant from;
        private Instant to;
        private Duration step;
        private Instant at;

        /** Sets a raw PromQL expression, replacing any metric selection. */
        public Builder query(String promql) {
            this.rawQuery = promql;
            this.metricName = null;
            this.labels.clear();
            this.regexLabels.clear();
            return this;
        }

        /** Selects a single metric by name. */
        public Builder metric(String metricName) {
            this.rawQuery = null;
            this.metricName = metricName;
            return this;
        }

        /** Restricts the query to one server. */
        public Builder serverId(long serverId) {
            return label("server_id", Long.toString(serverId));
        }

        /** Restricts the query to a set of servers by regex-matching their ids. */
        public Builder serverIds(Collection<Long> serverIds) {
            this.regexLabels.put("server_id", Promql.serverIdsRegex(serverIds));
            return this;
        }

        /** Adds an exact label match to the selection. */
        public Builder label(String key, String value) {
            this.labels.put(key, value);
            return this;
        }

        /** Start of a range query. */
        public Builder from(Instant from) {
            this.from = from;
            return this;
        }

        /** End of a range query. */
        public Builder to(Instant to) {
            this.to = to;
            return this;
        }

        /** Resolution of a range query. */
        public Builder step(Duration step) {
            this.step = step;
            return this;
        }

        /** Evaluation instant for an instant query. */
        public Builder at(Instant at) {
            this.at = at;
            return this;
        }

        /** Validates the selection and produces the query. */
        public VictoriaMetricsQuery build() {
            String promql = resolvePromql();
            if (promql == null || promql.isBlank()) {
                throw new IllegalArgumentException("Query requires promql via query() or metric()");
            }

            boolean hasFrom = this.from != null;
            boolean hasTo = this.to != null;
            if (hasFrom != hasTo) {
                throw new IllegalArgumentException("Range queries require both from and to");
            }

            if (hasFrom) {
                if (this.step == null || this.step.isZero() || this.step.isNegative()) {
                    throw new IllegalArgumentException("Range queries require a positive step");
                }
                if (!this.from.isBefore(this.to)) {
                    throw new IllegalArgumentException("from must be before to");
                }
                return new VictoriaMetricsQuery(promql, this.from, this.to, this.step, null);
            }

            Instant resolvedAt = this.at != null ? this.at : Instant.now();
            return new VictoriaMetricsQuery(promql, null, null, null, resolvedAt);
        }

        private String resolvePromql() {
            if (this.rawQuery != null) {
                return this.rawQuery;
            }
            if (this.metricName == null) {
                return null;
            }
            if (this.labels.isEmpty() && this.regexLabels.isEmpty()) {
                return this.metricName;
            }
            return Promql.vectorSelectorRegex(
                    List.of(this.metricName),
                    this.labels,
                    this.regexLabels
            );
        }
    }
}
