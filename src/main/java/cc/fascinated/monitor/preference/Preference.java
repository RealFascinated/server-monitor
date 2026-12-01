package cc.fascinated.monitor.preference;

import cc.fascinated.monitor.common.exception.impl.NotFoundException;

/**
 * A keyed configuration value, implemented by the global settings and per-user preference enums so
 * both resolve a stored key the same way.
 */
public interface Preference {
    /** Key the preference is stored under. */
    String getKey();

    /**
     * Finds the constant of {@code preferenceType} stored under {@code key}.
     *
     * @throws NotFoundException when no constant uses that key
     */
    static <P extends Enum<P> & Preference> P fromKey(Class<P> preferenceType, String key) {
        for (P preference : preferenceType.getEnumConstants()) {
            if (preference.getKey().equals(key)) {
                return preference;
            }
        }
        throw new NotFoundException("Unknown preference key: " + key);
    }
}
