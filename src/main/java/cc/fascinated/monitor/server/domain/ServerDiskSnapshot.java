package cc.fascinated.monitor.server.domain;

/** Latest disk usage shown in a server's inventory. */
public record ServerDiskSnapshot(
        Long usage,
        Long max
) {}
