package cc.fascinated.monitor.settings;

import cc.fascinated.monitor.preference.Preference;
import cc.fascinated.monitor.preference.PreferenceStore;
import cc.fascinated.monitor.preference.SettingType;
import lombok.AllArgsConstructor;
import lombok.Getter;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;

/** Reads and writes the global settings. */
@Service
public class SettingsService {
    private final PreferenceStore preferenceStore;

    public SettingsService(PreferenceStore preferenceStore) {
        this.preferenceStore = preferenceStore;
    }

    public List<SettingResponse> getSettings() {
        return Arrays.stream(Settings.values()).map(this::toResponse).toList();
    }

    public List<SettingResponse> getPublicSettings() {
        return Settings.getPublicSettings().stream().map(this::toResponse).toList();
    }

    /** Validates and stores one setting's value. */
    @Transactional
    public SettingResponse updateSetting(String key, Object value) {
        Settings setting = Settings.fromKey(key);
        setting.getType().validate(value);
        this.preferenceStore.save(setting.getKey(), PreferenceStore.GLOBAL_OWNER, value);
        return toResponse(setting);
    }

    private SettingResponse toResponse(Settings setting) {
        PreferenceStore.StoredPreference stored = this.preferenceStore.get(
                setting.getKey(), setting.getDefaultValue(), PreferenceStore.GLOBAL_OWNER);
        return new SettingResponse(setting.getKey(), setting.getType(), stored.value(), stored.lastModified());
    }

    /** The global settings the API exposes, with their types and defaults. */
    @AllArgsConstructor
    @Getter
    public enum Settings implements Preference {
        REGISTRATION_ENABLED("registration_enabled", SettingType.BOOLEAN, true, true);

        private final String key;
        private final SettingType type;
        private final Object defaultValue;
        private final boolean isPublic;

        static List<Settings> getPublicSettings() {
            return Arrays.stream(values()).filter(Settings::isPublic).toList();
        }

        static Settings fromKey(String key) {
            return Preference.fromKey(Settings.class, key);
        }

    }
}
