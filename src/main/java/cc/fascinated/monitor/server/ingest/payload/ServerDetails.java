package cc.fascinated.monitor.server.ingest.payload;

import jakarta.validation.constraints.NotBlank;

/** Static server inventory: addresses, CPU model, core counts, OS and uptime. */
public record ServerDetails(
        @NotBlank(message = "IP must not be empty")
        String ip,
        Integer coreCount,
        Integer threadCount,
        @NotBlank(message = "OS name must not be empty")
        String osName,
        @NotBlank(message = "OS version must not be empty")
        String osVersion,
        @NotBlank(message = "Kernel version must not be empty")
        String kernelVersion,
        Long uptimeSeconds,
        @NotBlank(message = "CPU model must not be empty")
        String cpuModel,
        Integer socketCount,
        Double cpuClockMhz
) {}
