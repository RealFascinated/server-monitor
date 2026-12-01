package cc.fascinated.monitor.settings;

import cc.fascinated.monitor.preference.SettingType;

import java.time.Instant;

/** One setting with its current value and when it last changed. */
public record SettingResponse(
        String key,
        SettingType type,
        Object value,
        Instant lastModified
) {}
