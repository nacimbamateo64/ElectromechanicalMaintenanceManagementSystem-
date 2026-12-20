package ec.edu.espe.electromechanicalmaintenancemanagementsystem.utils;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Money helpers shared by every layer: USD, BigDecimal, 2 decimals, HALF_UP rounding. */
public final class MoneyUtils {
    public static final int SCALE = 2;
    public static final RoundingMode ROUNDING = RoundingMode.HALF_UP;
    public static final BigDecimal ZERO = BigDecimal.ZERO.setScale(SCALE);

    private MoneyUtils() {
    }

    /** Rounds to 2 decimals with HALF_UP (null is treated as 0.00). */
    public static BigDecimal round(BigDecimal value) {
        return value == null ? ZERO : value.setScale(SCALE, ROUNDING);
    }

    /** "$12.50" style text used in tables, PDFs and messages. */
    public static String format(BigDecimal value) {
        return "$" + round(value).toPlainString();
    }
}
