package cc.fascinated.monitor.server.domain;

/** Latest memory usage shown in a server's inventory. */
public record ServerMemorySnapshot(
        Long usage,
        Long max
) {}
