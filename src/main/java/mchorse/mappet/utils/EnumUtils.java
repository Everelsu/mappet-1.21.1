package mchorse.mappet.utils;

public class EnumUtils {
    public static <T extends Enum<T>> T getValue(int index, T[] values, T defaultValue) {
        if (index >= 0 && index < values.length) {
            return values[index];
        }
        return defaultValue;
    }

    public static <T extends Enum<T>> T getValue(String name, T[] values, T defaultValue) {
        if (name == null) {
            return defaultValue;
        }
        for (T value : values) {
            if (value.name().equalsIgnoreCase(name)) {
                return value;
            }
        }
        return defaultValue;
    }
}
