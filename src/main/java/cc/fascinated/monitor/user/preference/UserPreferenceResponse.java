package cc.fascinated.monitor.user.preference;

import cc.fascinated.monitor.settings.SettingType;

import java.time.Instant;

/** One preference value with its type and when it last changed. */
public record UserPreferenceResponse(
        String key,
        SettingType type,
        Object value,
        Instant lastModified
) {}
