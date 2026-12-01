package cc.fascinated.monitor.metrics.vm.query;

import cc.fascinated.monitor.common.exception.impl.InternalServerException;
import cc.fascinated.monitor.common.util.Constants;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;

/** Runs PromQL queries against VictoriaMetrics and records their latency and outcome. */
@Component
public class VictoriaMetricsQueryClient {

    private final VictoriaMetricsProperties properties;
    private final HttpClient httpClient;
    private final VmCallObserver vmCallObserver;

    public VictoriaMetricsQueryClient(VictoriaMetricsProperties properties,
                                      VmCallObserver vmCallObserver) {
        this.properties = properties;
        this.vmCallObserver = vmCallObserver;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(properties.getConnectTimeout())
                .build();
    }

    /** Runs the query, timing it and recording whether it succeeded. */
    public VmQueryResponse execute(VictoriaMetricsQuery query) {
        long startedNanos = System.nanoTime();
        boolean success = false;
        try {
            VmQueryResponse response = executeInternal(query);
            success = true;
            return response;
        } finally {
            this.vmCallObserver.recordVmQuery((System.nanoTime() - startedNanos) / 1_000_000_000.0, success);
        }
    }

    private VmQueryResponse executeInternal(VictoriaMetricsQuery query) {
        URI uri = query.isRange() ? buildRangeUri(query) : buildInstantUri(query);
        HttpRequest request = HttpRequest.newBuilder()
                .uri(uri)
                .timeout(this.properties.getQueryTimeout())
                .GET()
                .build();
        try {
            HttpResponse<String> response = this.httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new InternalServerException(
                        "VictoriaMetrics query failed with status %d: %s".formatted(response.statusCode(), response.body())
                );
            }
            VmQueryResponse parsed = Constants.OBJECT_MAPPER.readValue(response.body(), VmQueryResponse.class);
            if (!"success".equals(parsed.status())) {
                throw new InternalServerException(
                        "VictoriaMetrics query failed: %s".formatted(parsed.error() != null ? parsed.error() : "unknown error")
                );
            }
            return parsed;
        } catch (InternalServerException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new InternalServerException("VictoriaMetrics query failed: %s".formatted(ex.getMessage()));
        }
    }

    private URI buildInstantUri(VictoriaMetricsQuery query) {
        StringBuilder url = new StringBuilder(this.properties.getQueryUrl());
        url.append("?query=").append(encode(query.promql()));
        url.append("&time=").append(query.at().getEpochSecond());
        return URI.create(url.toString());
    }

    private URI buildRangeUri(VictoriaMetricsQuery query) {
        StringBuilder url = new StringBuilder(this.properties.getQueryRangeUrl());
        url.append("?query=").append(encode(query.promql()));
        url.append("&start=").append(query.from().getEpochSecond());
        url.append("&end=").append(query.to().getEpochSecond());
        url.append("&step=").append(encode(query.stepParam()));
        return URI.create(url.toString());
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
