package cc.fascinated.monitor.alert.destination.delivery;

import cc.fascinated.monitor.alert.model.MonitorAlertProperties;
import lombok.experimental.UtilityClass;

import java.net.URI;

/** URL checks and masking shared by every webhook-style destination. */
@UtilityClass
class WebhookUrls {

    /** Parses the URL and enforces the configured scheme policy; throws {@link IllegalArgumentException} when it fails. */
    static URI parse(String config, MonitorAlertProperties properties) {
        URI uri;
        try {
            uri = URI.create(config.trim());
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Webhook URL is not a valid URL");
        }
        String scheme = uri.getScheme();
        boolean schemeOk = "https".equalsIgnoreCase(scheme) || (!properties.isRequireHttps() && "http".equalsIgnoreCase(scheme));
        if (!schemeOk) {
            throw new IllegalArgumentException("Webhook URL must use https");
        }
        return uri;
    }

    /** The scheme and host of a stored URL, the only part that is safe to show back. */
    static String origin(String config) {
        URI uri = URI.create(config);
        return "%s://%s".formatted(uri.getScheme(), uri.getAuthority());
    }
}
