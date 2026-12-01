package cc.fascinated.monitor.common.client;

import cc.fascinated.monitor.server.MonitorServerProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/** Checks whether the backend has outbound internet access, so offline sweeps do not misfire during a wider outage. */
@Service
@Slf4j
public class InternetConnectivityService {
    private final MonitorServerProperties serverProperties;
    private final HttpClient httpClient;

    public InternetConnectivityService(MonitorServerProperties serverProperties) {
        this.serverProperties = serverProperties;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(serverProperties.getConnectivityTimeout())
                .build();
    }

    /** True when the last probe could reach the internet. */
    public boolean isAvailable() {
        String probeUrl = this.serverProperties.getConnectivityProbeUrl();
        if (probeUrl == null || probeUrl.isBlank()) {
            return true;
        }
        Duration timeout = this.serverProperties.getConnectivityTimeout();
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(probeUrl))
                .timeout(timeout)
                .GET()
                .build();
        try {
            HttpResponse<Void> response = this.httpClient.send(request, HttpResponse.BodyHandlers.discarding());
            if (response.statusCode() >= 200 && response.statusCode() < 400) {
                return true;
            }
            log.warn("Internet connectivity probe returned status {}", response.statusCode());
            return false;
        } catch (Exception ex) {
            log.warn("Internet connectivity probe failed: {}", ex.getMessage());
            return false;
        }
    }
}
