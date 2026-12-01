package cc.fascinated.monitor.alert.model;

import cc.fascinated.monitor.common.util.Constants;
import cc.fascinated.monitor.metrics.server.catalog.VmMetricCatalog;
import lombok.experimental.UtilityClass;
import tools.jackson.core.type.TypeReference;

import java.util.Map;
import java.util.TreeMap;

/** Canonical series identity: the label set without {@code server_id}, as sorted JSON ("" when unlabelled). */
@UtilityClass
public class SeriesKeys {
    private static final TypeReference<TreeMap<String, String>> LABELS = new TypeReference<>() {};
    /** Label every stored series carries to say which server it belongs to. */
    public static final String SERVER_ID = "server_id";

    /** The labels that make a series distinct, sorted and without server_id. */
    public static Map<String, String> seriesLabels(Map<String, String> labels) {
        if (labels.size() <= 1 && (labels.isEmpty() || labels.containsKey(SERVER_ID))) {
            return Map.of();
        }
        Map<String, String> sorted = new TreeMap<>(labels);
        sorted.remove(SERVER_ID);
        return sorted;
    }

    /** Only the labels that identify a series of {@code metric}, dropping server_id and incidental labels. */
    public static Map<String, String> identityLabels(String metric, Map<String, String> labels) {
        Map<String, String> source = seriesLabels(labels);
        Map<String, String> identity = new TreeMap<>();
        for (String key : VmMetricCatalog.identityLabelsOf(metric)) {
            if (source.containsKey(key)) {
                identity.put(key, source.get(key));
            }
        }
        return identity;
    }

    /** Serialises the series labels into the key used for state lookups. */
    public static String keyOf(Map<String, String> seriesLabels) {
        return seriesLabels.isEmpty() ? "" : Constants.OBJECT_MAPPER.writeValueAsString(seriesLabels);
    }

    /** Parses a state key back into its series labels. */
    public static Map<String, String> labelsOf(String key) {
        return key.isEmpty() ? Map.of() : Constants.OBJECT_MAPPER.readValue(key, LABELS);
    }
}
