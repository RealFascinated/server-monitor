package cc.fascinated.monitor.common.util;

import lombok.experimental.UtilityClass;

/** String case conversions shared by the response builders. */
@UtilityClass
public class CaseUtils {
    /** Converts a snake_case name to the camelCase field name responses expose. */
    public static String toCamelCase(String snakeCase) {
        StringBuilder builder = new StringBuilder();
        boolean capitalizeNext = false;
        for (int i = 0; i < snakeCase.length(); i++) {
            char c = snakeCase.charAt(i);
            if (c == '_') {
                capitalizeNext = true;
                continue;
            }
            if (capitalizeNext) {
                builder.append(Character.toUpperCase(c));
                capitalizeNext = false;
            } else {
                builder.append(c);
            }
        }
        return builder.toString();
    }
}
