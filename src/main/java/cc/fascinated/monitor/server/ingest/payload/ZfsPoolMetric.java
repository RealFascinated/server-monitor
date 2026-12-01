package cc.fascinated.monitor.server.ingest.payload;

import jakarta.validation.constraints.NotBlank;

/** One ZFS pool's capacity, health and I/O figures. */
public record ZfsPoolMetric(
        @NotBlank(message = "Pool name must not be empty")
        String poolName,
        @NotBlank(message = "Pool health must not be empty")
        String health,
        double capacityPercent,
        long allocatedBytes,
        long freeBytes,
        long totalBytes,
        double fragmentationPercent,
        @NotBlank(message = "Scan state must not be empty")
        String scanState,
        double scanPercent,
        long readBps,
        long writeBps,
        long readIops,
        long writeIops,
        long checksumErrors
) {}
