package cc.fascinated.monitor.alert.event;

import cc.fascinated.monitor.common.exception.impl.BadRequestException;
import org.jetbrains.annotations.Nullable;

/** Which alert events a history query returns, by whether they are still firing. */
public enum AlertEventState {
    FIRING,
    RESOLVED;

    /**
     * Reads the lowercase API value at the request edge.
     *
     * @return the state, or null when {@code value} is null (both states)
     */
    @Nullable
    public static AlertEventState parse(@Nullable String value) {
        if (value == null) {
            return null;
        }
        return switch (value) {
            case "firing" -> FIRING;
            case "resolved" -> RESOLVED;
            default -> throw new BadRequestException("state must be firing or resolved");
        };
    }
}
