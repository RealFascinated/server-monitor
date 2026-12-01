package cc.fascinated.monitor.metrics.shared.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonUnwrapped;

/** Dashboard response for one server: its id plus the metrics, unwrapped into the same object. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ServerMetricsResponse(
        long id,
        @JsonUnwrapped MetricsResponse metrics
) {
}
