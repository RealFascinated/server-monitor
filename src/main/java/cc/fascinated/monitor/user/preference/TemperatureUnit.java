package cc.fascinated.monitor.metrics.shared.domain;

import cc.fascinated.monitor.preference.Preference;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;

/** How a user wants temperatures shown. Stored metrics and alert thresholds are always in Celsius. */
@RequiredArgsConstructor
@Getter
public enum TemperatureUnit implements Preference {
    CELSIUS("celsius", "°C", 1, 0),
    FAHRENHEIT("fahrenheit", "°F", 1.8, 32);

    private final String key;
    @Accessors(fluent = true)
    private final String symbol;
    private final double scale;
    private final double offset;

    /** Unit for a stored preference key, falling back to Celsius when the key is unknown. */
    public static TemperatureUnit fromKey(String key) {
        for (TemperatureUnit unit : values()) {
            if (unit.key.equals(key)) {
                return unit;
            }
        }
        return CELSIUS;
    }

    /** Converts a Celsius reading into this unit. */
    public double fromCelsius(double celsius) {
        return celsius * this.scale + this.offset;
    }
}
