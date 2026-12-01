package cc.fascinated.monitor.alert.model;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Min;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;
import java.util.List;

/** Alerting settings: delivery queue size, per-user rule limits and retry behaviour. */
@Getter
@Setter
@Validated
@ConfigurationProperties(prefix = "monitor.alerts")
public class MonitorAlertProperties {
    /**
     * Notifications waiting for delivery; further firing/repeat ones are dropped (and counted) when full.
     * Resolved notifications are always accepted so an alert never stays open because of a full queue.
     */
    @Min(1)
    private int queueCapacity = 1000;

    /** Maximum alert rules one user may own. */
    private int maxRulesPerUser = 100;

    /** Maximum alert groups one user may own. */
    private int maxGroupsPerUser = 20;

    /** Maximum alert destinations one user may own. */
    private int maxDestinationsPerUser = 20;

    /** Notifications for the same destination arriving within this window are sent together. */
    private Duration coalesceWindow = Duration.ofSeconds(5);

    /** A series that stops reporting for this long has its alert state closed. */
    private Duration stateTtl = Duration.ofMinutes(10);

    /** How long per-server rule snapshots are trusted before being reloaded. */
    private Duration cacheTtl = Duration.ofSeconds(60);

    /** Timeout for one webhook request. */
    private Duration httpTimeout = Duration.ofSeconds(10);

    /** Default for {@link #maxWindow}; the MCP tool descriptions advertise it, so it is a compile-time constant. */
    public static final int DEFAULT_MAX_WINDOW_SECONDS = 24 * 3600;

    /** Longest averaging window a rule may use. */
    private Duration maxWindow = Duration.ofSeconds(DEFAULT_MAX_WINDOW_SECONDS);

    /** Delivery attempts per notification batch before it is given up on. */
    private int maxDeliveryAttempts = 3;

    /** Most notifications the dispatcher coalesces into one batch. */
    @Min(1)
    private int maxBatchSize = 100;

    /** Delay before the first delivery retry; doubles with every further attempt. */
    private Duration baseBackoff = Duration.ofSeconds(1);

    /** Longest delay between delivery retries, also caps a destination's Retry-After. */
    private Duration maxRetryDelay = Duration.ofSeconds(30);

    /** Most series filters one rule may carry. */
    @Min(1)
    private int maxLabelFilters = 5;

    /** Longest value one series filter may have. */
    @Min(1)
    private int maxLabelValueLength = 128;

    /** Hosts a Discord webhook URL may point at. */
    private List<String> allowedWebhookHosts = List.of("discord.com", "discordapp.com", "ptb.discord.com", "canary.discord.com");

    /** Refuse webhook URLs that are not https. */
    private boolean requireHttps = true;

    /** True when the rule cache TTL is positive, as bean validation requires. */
    @AssertTrue(message = "monitor.alerts.cache-ttl must be positive")
    public boolean isCacheTtlPositive() {
        return !this.cacheTtl.isNegative() && !this.cacheTtl.isZero();
    }

    /** True when the retry delay is positive, as bean validation requires. */
    @AssertTrue(message = "monitor.alerts.base-backoff and max-retry-delay must be positive, base-backoff not above max-retry-delay")
    public boolean isRetryDelayValid() {
        return this.baseBackoff.isPositive() && this.maxRetryDelay.compareTo(this.baseBackoff) >= 0;
    }
}
