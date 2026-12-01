package cc.fascinated.monitor.user.preference;

import cc.fascinated.monitor.preference.Preference;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** How often the UI refreshes a chart, stored as a user preference. */
@RequiredArgsConstructor
@Getter
public enum MetricRefreshInterval implements Preference {
    TEN_SECONDS("10s"),
    THIRTY_SECONDS("30s"),
    ONE_MINUTE("1m"),
    NEVER("never");

    private final String key;
}
