package cc.fascinated.monitor.user.preference;

import cc.fascinated.monitor.metrics.shared.domain.TemperatureUnit;
import cc.fascinated.monitor.preference.Preference;
import cc.fascinated.monitor.preference.PreferenceStore;
import cc.fascinated.monitor.settings.SettingType;
import lombok.AllArgsConstructor;
import lombok.Getter;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;

/** Reads and writes the signed-in user's UI preferences. */
@Service
public class UserPreferencesService {
    private final PreferenceStore preferenceStore;

    public UserPreferencesService(PreferenceStore preferenceStore) {
        this.preferenceStore = preferenceStore;
    }

    /** Every preference of the user with its effective value, defaults included. */
    public List<UserPreferenceResponse> getPreferences(Long userId) {
        return Arrays.stream(Preferences.values()).map(preference -> toResponse(preference, userId)).toList();
    }

    /** Validates and stores one preference. */
    @Transactional
    public UserPreferenceResponse updatePreference(Long userId, String key, Object value) {
        Preferences preference = Preferences.fromKey(key);
        preference.getType().validate(value);
        this.preferenceStore.save(preference.getKey(), userId, value);
        return toResponse(preference, userId);
    }

    private UserPreferenceResponse toResponse(Preferences preference, Long userId) {
        PreferenceStore.StoredPreference stored = this.preferenceStore
                .read(preference.getKey(), preference.getDefaultValue(), userId);
        return new UserPreferenceResponse(preference.getKey(), preference.getType(), stored.value(), stored.lastModified());
    }

    /** The per-user preferences the UI can store, with their types and defaults. */
    @AllArgsConstructor
    @Getter
    public enum Preferences implements Preference {
        METRIC_DEFAULT_RANGE("metric_default_range", SettingType.enumeration(MetricTimeRange.class), "7d"),
        METRIC_REFRESH_INTERVAL("metric_refresh_interval", SettingType.enumeration(MetricRefreshInterval.class), "10s"),
        SIDEBAR_DETAILED_MODE("sidebar_detailed_mode", SettingType.BOOLEAN, false),
        SIDEBAR_COLUMNS_CPU("sidebar_columns_cpu", SettingType.BOOLEAN, true),
        SIDEBAR_COLUMNS_RAM("sidebar_columns_ram", SettingType.BOOLEAN, true),
        SIDEBAR_WIDTH("sidebar_width", SettingType.INTEGER, 224L),
        TEMPERATURE_UNIT("temperature_unit", SettingType.enumeration(TemperatureUnit.class), "celsius");

        private final String key;
        private final SettingType type;
        private final Object defaultValue;

        static Preferences fromKey(String key) {
            return Preference.fromKey(Preferences.class, key);
        }

    }
}
