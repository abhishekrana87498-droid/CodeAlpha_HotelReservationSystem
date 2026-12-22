package com.codealpha.hotel.util;

import java.util.regex.Pattern;

public final class InputValidator {

    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[a-zA-Z0-9_.-]{3,32}$");
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Pattern PHONE_PATTERN = Pattern.compile("^\\+?[0-9]{10,15}$");
    private static final Pattern ROOM_NUMBER_PATTERN = Pattern.compile("^[A-Za-z0-9-]{1,12}$");
    private static final Pattern UPI_PATTERN = Pattern.compile("^[A-Za-z0-9._-]{2,40}@[A-Za-z0-9]{2,20}$");

    private InputValidator() {
    }

    public static String requireUsername(String username) {
        String trimmed = safeTrim(username);
        if (!USERNAME_PATTERN.matcher(trimmed).matches()) {
            throw new IllegalArgumentException(
                "Username must be 3-32 characters using letters, digits, '.', '_' or '-'"
            );
        }
        return trimmed.toLowerCase();
    }

    public static String requireFullName(String fullName) {
        String trimmed = safeTrim(fullName);
        if (trimmed.length() < 2 || trimmed.length() > 80) {
            throw new IllegalArgumentException("Full name must be between 2 and 80 characters");
        }
        return trimmed;
    }

    public static String requireEmail(String email) {
        String trimmed = safeTrim(email);
        if (!EMAIL_PATTERN.matcher(trimmed).matches()) {
            throw new IllegalArgumentException("Enter a valid email address");
        }
        return trimmed.toLowerCase();
    }

    public static String requirePhone(String phone) {
        String cleaned = safeTrim(phone).replaceAll("[\\s-]+", "");
        if (!PHONE_PATTERN.matcher(cleaned).matches()) {
            throw new IllegalArgumentException("Phone number must contain 10 to 15 digits (optional leading +)");
        }
        return cleaned;
    }

    public static void requireStrongPassword(char[] password) {
        if (password == null || password.length < 8) {
            throw new IllegalArgumentException("Password must be at least 8 characters long");
        }
        boolean hasUpper = false;
        boolean hasLower = false;
        boolean hasDigit = false;
        for (char c : password) {
            if (Character.isUpperCase(c)) {
                hasUpper = true;
            } else if (Character.isLowerCase(c)) {
                hasLower = true;
            } else if (Character.isDigit(c)) {
                hasDigit = true;
            }
        }
        if (!hasUpper || !hasLower || !hasDigit) {
            throw new IllegalArgumentException("Password must include uppercase, lowercase, and a digit");
        }
    }

    public static String requireRoomNumber(String number) {
        String trimmed = safeTrim(number).toUpperCase();
        if (!ROOM_NUMBER_PATTERN.matcher(trimmed).matches()) {
            throw new IllegalArgumentException("Room number must be 1-12 alphanumeric characters");
        }
        return trimmed;
    }

    public static String requireCategory(String category) {
        String trimmed = safeTrim(category).toUpperCase();
        if (trimmed.length() < 2 || trimmed.length() > 30) {
            throw new IllegalArgumentException("Category must be between 2 and 30 characters");
        }
        return trimmed;
    }

    public static String requireUpiId(String upiId) {
        String trimmed = safeTrim(upiId);
        if (!UPI_PATTERN.matcher(trimmed).matches()) {
            throw new IllegalArgumentException("Enter a valid UPI ID (e.g. name@bank)");
        }
        return trimmed;
    }

    public static String safeTrim(String value) {
        return value == null ? "" : value.trim();
    }
}