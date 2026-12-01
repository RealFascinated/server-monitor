package cc.fascinated.monitor.metrics.shared.response;

import com.fasterxml.jackson.annotation.JsonAnyGetter;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;
import java.util.Map;

/** Common envelope of every metrics response: the window, its timestamps and one entry per section. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record MetricsResponse(
        Long from,
        Long to,
        Long step,
        List<Long> timestamps,
        @JsonIgnore Map<String, Object> sectionData
) {
    /** Section payloads, flattened into the top level of the JSON object. */
    @JsonAnyGetter
    public Map<String, Object> sections() {
        return this.sectionData;
    }
}
