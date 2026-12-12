package ec.edu.espe.electromechanicalmaintenancemanagementsystem.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import org.bson.types.Decimal128;

/**
 * Converts the values of a MongoDB document into Java types.
 * Documents imported with mongoimport may store numbers as Int32, Int64, Double
 * or Decimal128 and dates as BSON Date or text, so every reader accepts all of them.
 */
public final class MongoValues {

    private MongoValues() {
    }

    public static int integer(Map<String, Object> document, String key, int defaultValue) {
        Object value = document.get(key);
        if (value instanceof Number number) {
            return number.intValue();
        }
        if (value instanceof Decimal128 decimal) {
            return decimal.bigDecimalValue().intValue();
        }
        if (value instanceof String text && text.trim().matches("-?\\d+")) {
            return Integer.parseInt(text.trim());
        }
        return defaultValue;
    }

    public static Integer optionalInteger(Map<String, Object> document, String key) {
        return document.get(key) == null ? null : integer(document, key, 0);
    }

    public static String string(Map<String, Object> document, String key) {
        Object value = document.get(key);
        return value == null ? "" : String.valueOf(value);
    }

    public static boolean bool(Map<String, Object> document, String key, boolean defaultValue) {
        Object value = document.get(key);
        if (value instanceof Boolean flag) {
            return flag;
        }
        if (value instanceof String text) {
            return Boolean.parseBoolean(text);
        }
        return defaultValue;
    }

    public static BigDecimal decimal(Map<String, Object> document, String key) {
        Object value = document.get(key);
        BigDecimal result;
        if (value instanceof Decimal128 decimal) {
            result = decimal.bigDecimalValue();
        } else if (value instanceof BigDecimal decimal) {
            result = decimal;
        } else if (value instanceof Number number) {
            result = new BigDecimal(number.toString());
        } else if (value instanceof String text && !text.isBlank()) {
            result = new BigDecimal(text.trim());
        } else {
            result = BigDecimal.ZERO;
        }
        return result.setScale(2, RoundingMode.HALF_UP);
    }

    /** Date as ISO text (YYYY-MM-DD), the same format used by the model classes. */
    public static String date(Map<String, Object> document, String key) {
        Object value = document.get(key);
        if (value instanceof Date date) {
            return date.toInstant().atZone(ZoneOffset.UTC).toLocalDate().toString();
        }
        if (value == null) {
            return "";
        }
        String text = String.valueOf(value);
        return text.length() >= 10 ? text.substring(0, 10) : text;
    }

    public static List<Integer> integerList(Map<String, Object> document, String key) {
        List<Integer> numbers = new ArrayList<>();
        Object value = document.get(key);
        if (value instanceof List<?> list) {
            for (Object item : list) {
                if (item instanceof Number number) {
                    numbers.add(number.intValue());
                }
            }
        }
        return numbers;
    }

    @SuppressWarnings("unchecked")
    public static List<Map<String, Object>> documentList(Map<String, Object> document, String key) {
        List<Map<String, Object>> rows = new ArrayList<>();
        Object value = document.get(key);
        if (value instanceof List<?> list) {
            for (Object item : list) {
                if (item instanceof Map<?, ?> map) {
                    rows.add((Map<String, Object>) map);
                }
            }
        }
        return rows;
    }

    /** Money is stored as Decimal128 so it is exact to the cent. */
    public static Decimal128 money(BigDecimal amount) {
        BigDecimal value = amount == null ? BigDecimal.ZERO : amount;
        return new Decimal128(value.setScale(2, RoundingMode.HALF_UP));
    }

    /** ISO date text to BSON Date (00:00 UTC), the same convention used by the imported data. */
    public static Object toDate(String isoDate) {
        if (isoDate == null || isoDate.isBlank()) {
            return null;
        }
        try {
            return Date.from(LocalDate.parse(isoDate.trim().substring(0, 10)).atStartOfDay(ZoneOffset.UTC).toInstant());
        } catch (RuntimeException exception) {
            return isoDate;
        }
    }
}
