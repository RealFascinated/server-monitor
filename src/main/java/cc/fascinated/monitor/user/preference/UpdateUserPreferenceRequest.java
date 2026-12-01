package cc.fascinated.monitor.user.preference;

import jakarta.validation.constraints.NotNull;

/** Request body carrying a preference's new value. */
public record UpdateUserPreferenceRequest(@NotNull Object value) {}
