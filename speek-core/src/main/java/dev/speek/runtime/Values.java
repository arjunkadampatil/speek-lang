package dev.speek.runtime;

import java.math.BigDecimal;

public final class Values {

    private Values() {
    }

    public static String format(Object value) {
        if (value == null) {
            return "nothing";
        }
        if (value instanceof Double d) {
            if (d.isNaN() || d.isInfinite()) {
                return d.toString();
            }
            if (d == Math.rint(d) && Math.abs(d) < 1e15) {
                return Long.toString(d.longValue());
            }
            return BigDecimal.valueOf(d).stripTrailingZeros().toPlainString();
        }
        return value.toString();
    }

    public static String describe(Object value) {
        if (value == null) {
            return "nothing";
        }
        if (value instanceof String s) {
            return "the text \"" + s + "\"";
        }
        if (value instanceof Boolean) {
            return "a true/false value (" + value + ")";
        }
        return "the number " + format(value);
    }
}
