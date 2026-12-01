package cc.fascinated.monitor.server.domain;

/** Whether a server is reporting: awaiting its first contact, online, or gone quiet. */
public enum ServerStatus {
    ONLINE,
    OFFLINE,
    PENDING
}
