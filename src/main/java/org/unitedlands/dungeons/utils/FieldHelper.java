package org.unitedlands.dungeons.utils;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

import org.bukkit.command.CommandSender;
import org.unitedlands.dungeons.utils.annotations.Info;
import org.unitedlands.dungeons.utils.annotations.Range;
import org.unitedlands.utils.United;

public class FieldHelper {

    public static String getFieldValuesString(Class<?> clazz, Object o) {
        List<String> stringFields = new ArrayList<>();
        Field[] fields = clazz.getDeclaredFields();
        for (int i = 0; i < fields.length; i++) {
            fields[i].setAccessible(true);
            var info = fields[i].getAnnotation(Info.class);
            if (info != null) {
                try {
                    var value = fields[i].get(o);
                    stringFields.add("<bold><gold>" + fields[i].getName() + ": </gold></bold>" + value);
                } catch (Exception ex) {
                    United.logger().error(ex.getMessage());
                    continue;
                }
            }
        }
        return String.join(" | ", stringFields);
    }

    public static boolean setField(CommandSender sender, Object target, String fieldName, String arg) {
        try {
            Field field = target.getClass().getDeclaredField(fieldName);
            field.setAccessible(true);

            Class<?> fieldType = field.getType();

            Object value;
            if (fieldType == int.class || fieldType == Integer.class) {
                value = Integer.parseInt(arg);
            } else if (fieldType == double.class || fieldType == Double.class) {
                value = Double.parseDouble(arg);
            } else if (fieldType == long.class || fieldType == Long.class) {
                value = Long.parseLong(arg);
            } else if (fieldType == boolean.class || fieldType == Boolean.class) {
                if (!arg.equalsIgnoreCase("true") && !arg.equalsIgnoreCase("false"))
                    throw new IllegalArgumentException("Not a boolean: " + arg);
                value = Boolean.parseBoolean(arg);
            } else {
                if (arg.equals("NULL"))
                    value = null;
                else
                    value = arg;
            }

            if (value instanceof Number number && !isInRange(sender, field, number))
                return false;

            field.set(target, value);
            return true;

        } catch (NoSuchFieldException | IllegalAccessException e) {
            United.logger().error("Unable to set field " + fieldName + ": " + e.getMessage());
            United.messenger().send(sender, "general-errors.unknown-property", fieldName);
            return false;
        } catch (IllegalArgumentException e) {
            United.messenger().send(sender, "general-errors.invalid-property-value", arg, fieldName);
            return false;
        }
    }

    private static boolean isInRange(CommandSender sender, Field field, Number number) {
        var range = field.getAnnotation(Range.class);
        if (range == null)
            return true;

        double value = number.doubleValue();
        if (!Double.isNaN(value) && value >= range.min() && value <= range.max())
            return true;

        if (range.max() == Double.MAX_VALUE) {
            United.messenger().send(sender, "general-errors.value-too-small", field.getName(),
                    formatBound(range.min()));
        } else {
            United.messenger().send(sender, "general-errors.value-out-of-range", field.getName(),
                    formatBound(range.min()), formatBound(range.max()));
        }
        return false;
    }

    private static String formatBound(double bound) {
        if (bound == Math.rint(bound))
            return String.valueOf((long) bound);
        return String.valueOf(bound);
    }
}
