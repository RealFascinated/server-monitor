package cc.fascinated.monitor.settings;

import jakarta.validation.constraints.NotNull;

/** Request body carrying a setting's new value. */
public record UpdateSettingRequest(@NotNull Object value) {}
