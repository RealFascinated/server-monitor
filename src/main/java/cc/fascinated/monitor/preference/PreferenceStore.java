package cc.fascinated.monitor.preference;

import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Stores and caches preference values for both global settings and per-user preferences.
 * <p>
 * Values are cached because they are read on hot paths (the registration check, alert rendering),
 * while writes go to the row table and refresh the cache. Global settings are owned by
 * {@link #GLOBAL_OWNER}; user preferences by their user id.
 */
@Component
public class PreferenceStore {
    /** Cache owner of the global settings, which belong to no user. */
    public static final long GLOBAL_OWNER = 0L;

    private final SettingRepository settingRepository;
    private final UserPreferenceRepository userPreferenceRepository;
    private final Map<Long, Map<String, Object>> cache = new ConcurrentHashMap<>();

    public PreferenceStore(SettingRepository settingRepository, UserPreferenceRepository userPreferenceRepository) {
        this.settingRepository = settingRepository;
        this.userPreferenceRepository = userPreferenceRepository;
    }

    /**
     * Effective global value of the preference stored under {@code key}, read through the cache.
     */
    public Object get(String key, Object defaultValue) {
        return get(key, defaultValue, GLOBAL_OWNER);
    }

    /**
     * Effective value of the preference stored under {@code key} for {@code ownerId}, read through the cache.
     */
    public Object get(String key, Object defaultValue, long ownerId) {
        return cachedValues(ownerId).computeIfAbsent(key, ignored -> load(key, defaultValue, ownerId).value());
    }

    /**
     * @param value        the effective value, the stored one or the constant's default
     * @param lastModified when the stored value was written, or null while it is still the default
     */
    public record StoredPreference(Object value, Instant lastModified) {}

    /**
     * Stored value and its timestamp, read from the database so a stale cache is never reported.
     */
    public StoredPreference read(String key, Object defaultValue, long ownerId) {
        return load(key, defaultValue, ownerId);
    }

    /**
     * Persists {@code value} under {@code key} and updates the cache.
     */
    public void save(String key, long ownerId, Object value) {
        if (ownerId == GLOBAL_OWNER) {
            this.settingRepository.save(new SettingRow(key, value));
        } else {
            this.userPreferenceRepository.save(new UserPreferenceRow(ownerId, key, value));
        }
        cachedValues(ownerId).put(key, value);
    }

    /** Drops every cached value, so the next read goes back to the database. */
    public void clear() {
        this.cache.clear();
    }

    private StoredPreference load(String key, Object defaultValue, long ownerId) {
        if (ownerId == GLOBAL_OWNER) {
            Optional<SettingRow> row = this.settingRepository.findById(key);
            return new StoredPreference(
                    row.map(SettingRow::getValue).orElse(defaultValue),
                    row.map(SettingRow::getLastModified).orElse(null)
            );
        }
        Optional<UserPreferenceRow> row = this.userPreferenceRepository
                .findById(new UserPreferenceRow.Id(ownerId, key));
        return new StoredPreference(
                row.map(UserPreferenceRow::getValue).orElse(defaultValue),
                row.map(UserPreferenceRow::getLastModified).orElse(null)
        );
    }

    private Map<String, Object> cachedValues(long ownerId) {
        return this.cache.computeIfAbsent(ownerId, id -> new ConcurrentHashMap<>());
    }
}
