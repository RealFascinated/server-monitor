package cc.fascinated.monitor.metrics.vm.query;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;

/** Fluent builder for the small PromQL expressions the platform metrics are made of. */
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public final class PromqlQueryBuilder {
    private String expression;

    /** Starts an expression on a bare metric name. */
    public static PromqlQueryBuilder metric(String name) {
        return new PromqlQueryBuilder(name);
    }

    /** Wraps the expression so far in rate() over the given window. */
    public PromqlQueryBuilder rate(String window) {
        this.expression = "rate(" + this.expression + "[" + window + "])";
        return this;
    }

    /** Multiplies the expression so far by a constant. */
    public PromqlQueryBuilder multiply(double factor) {
        this.expression = this.expression + " * " + formatDouble(factor);
        return this;
    }

    /** The finished PromQL expression. */
    public String build() {
        return this.expression;
    }

    private static String formatDouble(double value) {
        if (value == (long) value) {
            return Long.toString((long) value);
        }
        return Double.toString(value);
    }
}
