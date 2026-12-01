package cc.fascinated.monitor.alert.destination;

import cc.fascinated.monitor.alert.destination.delivery.AlertDestinationTarget;
import cc.fascinated.monitor.alert.model.AlertNotification;
import cc.fascinated.monitor.alert.destination.delivery.DiscordMessages;
import cc.fascinated.monitor.alert.destination.delivery.WebhookMessages;
import cc.fascinated.monitor.alert.model.MonitorAlertProperties;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;

/** Kind of notification destination a rule group can deliver to. */
public enum AlertDestination {
    DISCORD_WEBHOOK(
            AlertDestinationTarget::webhook,
            (alerts, target) -> DiscordMessages.payloads(alerts).forEach(target::postJson),
            DiscordMessages::validateWebhookUrl,
            DiscordMessages::maskWebhookUrl
    ),
    WEBHOOK(
            AlertDestinationTarget::webhook,
            (alerts, target) -> target.postJson(WebhookMessages.payload(alerts)),
            WebhookMessages::validateUrl,
            WebhookMessages::maskUrl
    );

    private final TargetFactory targetFactory;
    private final AlertSender sender;
    private final ConfigValidator validator;
    private final ConfigMasker masker;

    AlertDestination(TargetFactory targetFactory, AlertSender sender, ConfigValidator validator, ConfigMasker masker) {
        this.targetFactory = targetFactory;
        this.sender = sender;
        this.validator = validator;
        this.masker = masker;
    }

    /** The send target for a stored (decrypted) config, sharing the given HTTP client. */
    public AlertDestinationTarget target(String config, HttpClient httpClient, Duration timeout) {
        return this.targetFactory.create(config, httpClient, timeout);
    }

    /** Delivers the given alerts to this destination's target. */
    public void send(List<AlertNotification> alerts, AlertDestinationTarget target) {
        this.sender.send(alerts, target);
    }

    /** @return the normalised config to store; throws {@link IllegalArgumentException} when invalid */
    public String validateConfig(String config, MonitorAlertProperties properties) {
        return this.validator.validate(config, properties);
    }

    /** A form of the stored config that is safe to show back to the user. */
    public String mask(String config) {
        return this.masker.mask(config);
    }

    @FunctionalInterface
    private interface TargetFactory {
        AlertDestinationTarget create(String config, HttpClient httpClient, Duration timeout);
    }

    /** Delivers alerts to one destination; receives a list so a burst can be coalesced into fewer messages. */
    @FunctionalInterface
    private interface AlertSender {
        void send(List<AlertNotification> alerts, AlertDestinationTarget target);
    }

    @FunctionalInterface
    private interface ConfigValidator {
        String validate(String config, MonitorAlertProperties properties);
    }

    @FunctionalInterface
    private interface ConfigMasker {
        String mask(String config);
    }
}
