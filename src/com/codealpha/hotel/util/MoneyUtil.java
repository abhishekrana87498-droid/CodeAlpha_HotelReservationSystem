package com.codealpha.hotel.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.util.Locale;

public final class MoneyUtil {

    private static final Locale INDIA = Locale.forLanguageTag("en-IN");

    private MoneyUtil() {
    }

    public static String formatPaise(long paise) {
        BigDecimal rupees = BigDecimal.valueOf(paise, 2);
        NumberFormat fmt = NumberFormat.getCurrencyInstance(INDIA);
        fmt.setMinimumFractionDigits(2);
        fmt.setMaximumFractionDigits(2);
        return fmt.format(rupees);
    }

    public static String formatPaiseWholeOrDecimal(long paise) {
        if (paise % 100 == 0) {
            NumberFormat fmt = NumberFormat.getCurrencyInstance(INDIA);
            fmt.setMinimumFractionDigits(0);
            fmt.setMaximumFractionDigits(0);
            return fmt.format(BigDecimal.valueOf(paise / 100));
        }
        return formatPaise(paise);
    }

    public static long parseRupeesToPaise(String rupeeInput) {
        if (rupeeInput == null || rupeeInput.isBlank()) {
            throw new IllegalArgumentException("Amount is required");
        }
        String cleaned = rupeeInput.trim().replace(",", "").replace("₹", "");
        try {
            BigDecimal rupees = new BigDecimal(cleaned);
            if (rupees.scale() > 2) {
                throw new IllegalArgumentException("Amount cannot have more than 2 decimal places");
            }
            return rupees.multiply(BigDecimal.valueOf(100))
                .setScale(0, RoundingMode.UNNECESSARY)
                .longValueExact();
        } catch (NumberFormatException | ArithmeticException ex) {
            throw new IllegalArgumentException("Invalid rupee amount: " + rupeeInput, ex);
        }
    }

    public static String paiseToEditableRupees(long paise) {
        BigDecimal bd = BigDecimal.valueOf(paise, 2);
        return paise % 100 == 0 ? String.valueOf(paise / 100) : bd.toPlainString();
    }
}