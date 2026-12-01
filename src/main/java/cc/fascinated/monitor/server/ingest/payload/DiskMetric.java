package cc.fascinated.monitor.server.ingest.payload;

import jakarta.validation.constraints.NotBlank;

/** One mount point's capacity and I/O figures from the agent. */
public record DiskMetric(
        @NotBlank(message = "Disk name must not be empty")
        String diskName,
        Long usedBytes,
        Long totalBytes,
        Long ioReadBytesPerSecond,
        Long ioWriteBytesPerSecond,
        Double ioUsagePercent,
        Double ioWaitMilliseconds,
        Long inodeUsed,
        Long inodeTotal,
        Long readIops,
        Long writeIops,
        Long readLatencyMs,
        Long writeLatencyMs
) {}
