package cc.fascinated.monitor.metrics.shared.response;

import cc.fascinated.monitor.common.util.CaseUtils;
import cc.fascinated.monitor.metrics.vm.query.Promql;
import com.fasterxml.jackson.annotation.JsonValue;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** One entity in a labelled dashboard section: its labels plus a series per metric field. */
public record LabeledSeries(LinkedHashMap<String, Object> fields) {
    /** Serialises the entity as just its label and field map. */
    @JsonValue
    public LinkedHashMap<String, Object> json() {
        return this.fields;
    }

    /** Creates an entity seeded with the given labels, in the order they should appear in JSON. */
    public static LabeledSeries create(Map<String, String> labels, String[] identityLabels) {
        LinkedHashMap<String, Object> fields = new LinkedHashMap<>();
        for (String label : identityLabels) {
            fields.put(labelJsonKey(label), labels.get(label));
        }
        return new LabeledSeries(fields);
    }

    /** Stores this metric's values, merging them point by point with a series that already exists. */
    public void putSeries(String fieldName, List<Double> values) {
        Object existing = this.fields.get(fieldName);
        if (existing instanceof List<?> existingValues) {
            this.fields.put(fieldName, mergeValues(existingValues, values));
        } else {
            this.fields.put(fieldName, values);
        }
    }

    private static List<Double> mergeValues(List<?> left, List<Double> right) {
        List<Double> merged = new ArrayList<>(left.size());
        for (int index = 0; index < left.size(); index++) {
            Double leftValue = (Double) left.get(index);
            Double rightValue = right.get(index);
            merged.add(leftValue != null ? leftValue : rightValue);
        }
        return merged;
    }

    /** Refreshes the stored label values from a newer sample, so renames show up in the response. */
    public void refreshLabels(Map<String, String> labels, String[] identityLabels) {
        for (String label : identityLabels) {
            String value = labels.get(label);
            if (value != null) {
                this.fields.put(labelJsonKey(label), value);
            }
        }
    }

    private static String labelJsonKey(String label) {
        return CaseUtils.toCamelCase(label);
    }
}
