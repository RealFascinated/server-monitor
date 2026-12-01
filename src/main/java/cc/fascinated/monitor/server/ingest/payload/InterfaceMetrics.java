package cc.fascinated.monitor.server.ingest.payload;

import jakarta.validation.constraints.NotBlank;

/** One network interface's counters and rates from the agent. */
public record InterfaceMetrics(
        @NotBlank(message = "Interface name must not be empty")
        String interfaceName,
        Long rxBytesPerSecond,
        Long txBytesPerSecond,
        Long rxPacketsPerSecond,
        Long txPacketsPerSecond,
        Long rxErrorsPerSecond,
        Long txErrorsPerSecond,
        Long rxDropsPerSecond,
        Long txDropsPerSecond
) {}
