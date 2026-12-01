package cc.fascinated.monitor.alert.destination.delivery;

import cc.fascinated.monitor.alert.destination.AlertDestinationRow;
import cc.fascinated.monitor.common.security.EncryptionService;
import cc.fascinated.monitor.alert.model.MonitorAlertProperties;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;

/** Builds the send target for a stored destination: decrypts its address and pairs it with the shared HTTP client. */
@Component
public class AlertDestinationTargets {
    private final EncryptionService encryptionService;
    private final MonitorAlertProperties properties;
    private final HttpClient httpClient;

    public AlertDestinationTargets(EncryptionService encryptionService, MonitorAlertProperties properties) {
        this.encryptionService = encryptionService;
        this.properties = properties;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(properties.getHttpTimeout())
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
    }

    /** Builds the delivery target for a stored destination of any kind. */
    public AlertDestinationTarget forDestination(AlertDestinationRow destination) {
        String config = this.encryptionService.decrypt(destination.getConfigEncrypted());
        return new AlertDestinationTarget(this.httpClient, URI.create(config), this.properties.getHttpTimeout());
    }
}
