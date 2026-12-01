package cc.fascinated.monitor.metrics.shared.domain;

import cc.fascinated.monitor.common.util.NumberUtils;
import cc.fascinated.monitor.user.preference.TemperatureUnit;

/** Unit a metric is measured in, used to format alert values for humans. */
public enum AlertUnit {
    PERCENT,
    BYTES,
    BYTES_PER_SECOND,
    MILLISECONDS,
    TEMPERATURE,
    WATTS,
    COUNT,
    /** A 1 = healthy, 0 = unhealthy gauge, such as server up or drive health. */
    STATE,
    NONE;

    /** Formats a value in its stored unit; temperatures are shown in the reader's preferred unit. */
    public String format(double value, TemperatureUnit temperatureUnit) {
        return switch (this) {
            case PERCENT -> NumberUtils.format(value, 2) + "%";
            case BYTES -> NumberUtils.formatBytes(value);
            case BYTES_PER_SECOND -> NumberUtils.formatBytes(value) + "/s";
            case MILLISECONDS -> NumberUtils.format(value, 1) + " ms";
            case TEMPERATURE -> NumberUtils.format(temperatureUnit.fromCelsius(value), 1) + temperatureUnit.symbol();
            case WATTS -> NumberUtils.format(value, 1) + " W";
            case STATE -> value >= 0.5 ? "healthy" : "unhealthy";
            case COUNT, NONE -> NumberUtils.format(value, 2);
        };
    }

    /** False for {@link #STATE} gauges, which have no value or threshold to show beyond healthy or unhealthy. */
    public boolean isMeasured() {
        return this != STATE;
    }

    /** What a firing alert says after "is": "above 90%", or "unhealthy" for a state gauge. */
    public String describeFiring(AlertOperator operator, double threshold, TemperatureUnit temperatureUnit) {
        return this == STATE ? "unhealthy" : operator.phrase() + " " + format(threshold, temperatureUnit);
    }

    /** What a resolved alert says after "is": "back below 90%", or "healthy again" for a state gauge. */
    public String describeRecovered(AlertOperator operator, double threshold, TemperatureUnit temperatureUnit) {
        return this == STATE ? "healthy again" : operator.recoveryPhrase() + " " + format(threshold, temperatureUnit);
    }
}
