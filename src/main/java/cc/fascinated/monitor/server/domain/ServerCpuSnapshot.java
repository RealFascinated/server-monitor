package cc.fascinated.monitor.server.domain;

/** Latest CPU figures shown in a server's inventory. */
public record ServerCpuSnapshot(
        Double percent,
        Double user,
        Double system,
        Double iowait,
        Double steal
) {}
