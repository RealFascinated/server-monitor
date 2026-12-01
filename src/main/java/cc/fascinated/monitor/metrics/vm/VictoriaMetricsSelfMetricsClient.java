package cc.fascinated.monitor.metrics.vm;

import cc.fascinated.monitor.metrics.vm.query.VictoriaMetricsProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Optional;
import java.util.OptionalLong;

import static cc.fascinated.monitor.metrics.vm.PrometheusTextMetrics.sumGaugeValues;
import static cc.fascinated.monitor.metrics.vm.PrometheusTextMetrics.sumGaugeValuesExcludingLabelPrefix;

/** Reads storage usage and datapoint counts from VictoriaMetrics' own metrics endpoint for the admin view. */
@Component
@Slf4j
public class VictoriaMetricsSelfMetricsClient {
    /** VictoriaMetrics' own storage usage and datapoint count, each empty when the endpoint did not report it. */
    public record SelfMetrics(OptionalLong storageSizeBytes, OptionalLong datapointCount) {}

    private final VictoriaMetricsProperties properties;
    private final HttpClient httpClient;

    public VictoriaMetricsSelfMetricsClient(VictoriaMetricsProperties properties) {
        this.properties = properties;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(properties.getConnectTimeout())
                .build();
    }

    /** Fetches the self-metrics; both values are empty when VictoriaMetrics cannot be reached. */
    public SelfMetrics read() {
        Optional<String> body = fetchMetricsBody();
        if (body.isEmpty()) {
            return new SelfMetrics(OptionalLong.empty(), OptionalLong.empty());
        }
        String metrics = body.get();
        return new SelfMetrics(
                sumGaugeValues(metrics, "vm_data_size_bytes"),
                sumGaugeValuesExcludingLabelPrefix(metrics, "vm_rows", "type", "indexdb")
        );
    }

    private Optional<String> fetchMetricsBody() {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(this.properties.getMetricsUrl()))
                    .timeout(this.properties.getQueryTimeout())
                    .GET()
                    .build();
            HttpResponse<String> response = this.httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                log.warn("VictoriaMetrics /metrics returned status {}", response.statusCode());
                return Optional.empty();
            }
            return Optional.of(response.body());
        } catch (Exception ex) {
            log.warn("Failed to read VictoriaMetrics self metrics: {}", ex.getMessage());
            return Optional.empty();
        }
    }
}
