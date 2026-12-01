package cc.fascinated.monitor.metrics.vm;

import cc.fascinated.monitor.metrics.vm.query.Promql;
import cc.fascinated.monitor.metrics.vm.query.VictoriaMetricsProperties;
import cc.fascinated.monitor.metrics.vm.query.VmCallObserver;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.nio.charset.StandardCharsets;

/** Writes Prometheus-format batches to VictoriaMetrics and records how each flush went. */
@Component
public class VictoriaMetricsWriteClient {
    private final VictoriaMetricsProperties properties;
    private final HttpClient httpClient;
    private final VmCallObserver vmCallObserver;

    public VictoriaMetricsWriteClient(VictoriaMetricsProperties properties,
                                      VmCallObserver vmCallObserver) {
        this.properties = properties;
        this.vmCallObserver = vmCallObserver;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(properties.getConnectTimeout())
                .build();
    }

    /** Sends one prepared exposition body, timing it and recording success or failure. */
    public void flush(String body) {
        if (body.isEmpty()) {
            return;
        }
        long startedNanos = System.nanoTime();
        boolean success = false;
        try {
            flushInternal(body);
            success = true;
        } finally {
            this.vmCallObserver.recordVmWrite((System.nanoTime() - startedNanos) / 1_000_000_000.0, success);
        }
    }

    private void flushInternal(String body) {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(this.properties.getImportUrl()))
                .header("Content-Type", "text/plain")
                .timeout(this.properties.getWriteTimeout())
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        VmHttp.send(this.httpClient, request, "VictoriaMetrics import");
    }

    /** Deletes every series stored for one server, used when that server is removed. */
    public void deleteSeriesForServer(long serverId) {
        String match = Promql.serverSelector(serverId);
        String body = "match[]=" + URLEncoder.encode(match, StandardCharsets.UTF_8);
        HttpRequest request = HttpRequest.newBuilder()
                .uri(this.deleteSeriesUri())
                .header("Content-Type", "application/x-www-form-urlencoded")
                .timeout(this.properties.getWriteTimeout())
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        VmHttp.send(this.httpClient, request, "VictoriaMetrics delete_series");
    }

    private URI deleteSeriesUri() {
        String url = this.properties.getDeleteSeriesUrl();
        String authKey = this.properties.deleteAuthKey();
        if (authKey.isEmpty()) {
            return URI.create(url);
        }
        String separator = url.contains("?") ? "&" : "?";
        return URI.create(url + separator + "authKey=" + URLEncoder.encode(authKey, StandardCharsets.UTF_8));
    }
}
