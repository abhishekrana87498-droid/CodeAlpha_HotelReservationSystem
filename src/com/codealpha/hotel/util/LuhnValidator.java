package com.codealpha.hotel.util;

public final class LuhnValidator {

    private LuhnValidator() {
    }

    public static String digitsOnly(String rawCardNumber) {
        if (rawCardNumber == null) {
            return "";
        }
        return rawCardNumber.replaceAll("[\\s-]+", "");
    }

    public static boolean isValid(String rawCardNumber) {
        String digits = digitsOnly(rawCardNumber);
        if (digits.length() < 13 || digits.length() > 19) {
            return false;
        }
        int sum = 0;
        boolean doubleDigit = false;
        for (int i = digits.length() - 1; i >= 0; i--) {
            char c = digits.charAt(i);
            if (c < '0' || c > '9') {
                return false;
            }
            int n = c - '0';
            if (doubleDigit) {
                n *= 2;
                if (n > 9) {
                    n -= 9;
                }
            }
            sum += n;
            doubleDigit = !doubleDigit;
        }
        return sum % 10 == 0;
    }

    public static String maskCardNumber(String rawCardNumber) {
        String digits = digitsOnly(rawCardNumber);
        if (digits.length() < 4) {
            throw new IllegalArgumentException("Card number too short to mask");
        }
        String last4 = digits.substring(digits.length() - 4);
        return "**** **** **** " + last4;
    }
}