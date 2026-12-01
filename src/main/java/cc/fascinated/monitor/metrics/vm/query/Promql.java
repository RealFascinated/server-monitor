package cc.fascinated.monitor.metrics.vm.query;

import lombok.experimental.UtilityClass;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Helpers for building and escaping the PromQL selectors shared by queries and the write client. */
@UtilityClass
public class Promql {
    /** Appends a label value to a selector, escaping backslashes and quotes so the match stays valid. */
    public static void appendEscapedLabelValue(StringBuilder builder, String value) {
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c == '\\' || c == '"') {
                builder.append('\\');
            }
            builder.append(c);
        }
    }

    /** Alternation of server ids for a server_id regex label match. */
    public static String serverIdsRegex(Collection<Long> serverIds) {
        return serverIds.stream().map(String::valueOf).collect(Collectors.joining("|"));
    }

    /**
     * Selector for every series one server reported, so each single-server query formats the same
     * label match: {@code {server_id="1"}}.
     */
    public static String serverSelector(long serverId) {
        return "{server_id=\"%d\"}".formatted(serverId);
    }

    /**
     * One server's series minus every metric whose name matches the regex, letting a bulk dashboard
     * lookup skip the names it never serves without listing all the ones it does.
     */
    public static String serverSelector(long serverId, String excludedMetricNamesRegex) {
        return "{server_id=\"%d\",__name__!~\"%s\"}".formatted(serverId, excludedMetricNamesRegex);
    }

    /** Selector matching any of the given metric names with only exact label matches. */
    public static String vectorSelectorRegex(Collection<String> metricNames, Map<String, String> exactLabels) {
        return vectorSelectorRegex(metricNames, exactLabels, Map.of());
    }

    /** Selector matching any of the given metric names, plus exact and regex label matches. */
    public static String vectorSelectorRegex(
            Collection<String> metricNames,
            Map<String, String> exactLabels,
            Map<String, String> regexLabels
    ) {
        StringBuilder builder = new StringBuilder("{__name__=~\"");
        builder.append(String.join("|", metricNames));
        builder.append('"');
        appendExactLabels(builder, exactLabels);
        appendRegexLabels(builder, regexLabels);
        builder.append('}');
        return builder.toString();
    }

    /** Selector matching the metric-name regex, plus exact and regex label matches. */
    public static String vectorSelectorRegex(
            String metricNamesRegex,
            Map<String, String> exactLabels,
            Map<String, String> regexLabels
    ) {
        StringBuilder builder = new StringBuilder("{__name__=~\"");
        builder.append(metricNamesRegex);
        builder.append('"');
        appendExactLabels(builder, exactLabels);
        appendRegexLabels(builder, regexLabels);
        builder.append('}');
        return builder.toString();
    }

    /** The metrics and labels one branch of an {@link #vectorSelectorAnyOf} selector matches. */
    public record SelectorFilter(
            Collection<String> metricNames,
            Map<String, String> exactLabels,
            Map<String, String> regexLabels
    ) {
    }

    /**
     * One selector that matches any of the filters, e.g. {@code {__name__=~"a",x="1" or __name__=~"b",y="2"}}.
     * Unlike {@code selector1 or selector2}, this does not drop a series just because another branch
     * returned one with the same labels under a different metric name.
     */
    public static String vectorSelectorAnyOf(List<SelectorFilter> filters) {
        StringBuilder builder = new StringBuilder("{");
        boolean first = true;
        for (SelectorFilter filter : filters) {
            if (!first) {
                builder.append(" or ");
            }
            builder.append("__name__=~\"").append(String.join("|", filter.metricNames())).append('"');
            appendExactLabels(builder, filter.exactLabels());
            appendRegexLabels(builder, filter.regexLabels());
            first = false;
        }
        return builder.append('}').toString();
    }

    private static void appendExactLabels(StringBuilder builder, Map<String, String> labels) {
        for (Map.Entry<String, String> entry : labels.entrySet()) {
            builder.append(',');
            builder.append(entry.getKey());
            builder.append("=\"");
            appendEscapedLabelValue(builder, entry.getValue());
            builder.append('"');
        }
    }

    private static void appendRegexLabels(StringBuilder builder, Map<String, String> labels) {
        for (Map.Entry<String, String> entry : labels.entrySet()) {
            builder.append(',');
            builder.append(entry.getKey());
            builder.append("=~\"");
            appendEscapedLabelValue(builder, entry.getValue());
            builder.append('"');
        }
    }
}
