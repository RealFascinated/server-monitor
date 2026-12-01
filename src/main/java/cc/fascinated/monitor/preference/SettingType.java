package cc.fascinated.monitor.preference;

import cc.fascinated.monitor.common.exception.impl.BadRequestException;
import cc.fascinated.monitor.preference.Preference;
import com.fasterxml.jackson.annotation.JsonValue;

/** The value shape of a setting, which decides how a stored value is validated. */
public abstract class SettingType {
    public static final SettingType BOOLEAN = new SimpleType("BOOLEAN", Boolean.class);
    public static final SettingType STRING = new SimpleType("STRING", String.class);
    public static final SettingType INTEGER = new SimpleType("INTEGER", Long.class);

    private final String name;

    private SettingType(String name) {
        this.name = name;
    }

    /** A setting restricted to the constants of {@code enumClass}, matched by {@link Preference#getKey()}. */
    public static <E extends Enum<E> & Preference> SettingType enumeration(Class<E> enumClass) {
        return new EnumType(enumClass);
    }

    /** Name the type is serialised under. */
    @JsonValue
    public String name() {
        return this.name;
    }

    /** Rejects a value that is not valid for this setting type. */
    public abstract void validate(Object value);

    private static void requireValue(Object value) {
        if (value == null) {
            throw new BadRequestException("Setting value is required");
        }
    }

    private static final class SimpleType extends SettingType {
        private final Class<?> clazz;

        private SimpleType(String name, Class<?> clazz) {
            super(name);
            this.clazz = clazz;
        }

        @Override
        public void validate(Object value) {
            requireValue(value);
            if (this.clazz.isInstance(value) || (this.clazz == Long.class && value instanceof Integer)) {
                return;
            }
            throw new BadRequestException("Expected " + this.clazz.getSimpleName() + " value");
        }
    }

    private static final class EnumType extends SettingType {
        private final Preference[] constants;

        private <E extends Enum<E> & Preference> EnumType(Class<E> enumClass) {
            super("ENUM");
            this.constants = enumClass.getEnumConstants();
        }

        @Override
        public void validate(Object value) {
            requireValue(value);
            if (!(value instanceof String string)) {
                throw new BadRequestException("Expected string value");
            }
            for (Preference constant : this.constants) {
                if (constant.getKey().equals(string)) {
                    return;
                }
            }
            throw new BadRequestException("Invalid value: " + string);
        }
    }
}
