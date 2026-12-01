package cc.fascinated.monitor.server.ingest.payload;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/** One temperature sensor's reading. */
public record TemperatureMetric(
        @NotBlank(message = "Sensor name must not be empty")
        String sensor,
        @NotNull(message = "Temperature must not be null")
        Double celsius
) {}
