package cc.fascinated.monitor.common.client;

/** Who made a request: the encrypted address and user agent stored on sessions. */
public record ClientInfo(
        String ipEncrypted,
        String userAgent
) {
}
