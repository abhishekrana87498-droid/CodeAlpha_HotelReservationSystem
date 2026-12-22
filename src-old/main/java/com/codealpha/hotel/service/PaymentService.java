package com.codealpha.hotel.service;

/** Simulated payments. Full card numbers are never stored. */
public final class PaymentService {
    public enum Method { CARD, UPI, CASH }

    private PaymentService() { }

    public static String pay(Method method, String detail) {
        String d = detail.trim();
        return switch (method) {
            case CARD -> {
                d = d.replace(" ", "");
                if (!d.matches("\\d{16}") || !luhn(d))
                    throw new IllegalArgumentException("Invalid card. Test card: 4111111111111111");
                yield "Card ****" + d.substring(12);
            }
            case UPI -> {
                if (!d.matches("[\\w.\\-]+@[A-Za-z]+"))
                    throw new IllegalArgumentException("Enter a UPI ID such as name@bank");
                yield "UPI";
            }
            case CASH -> "Pay at hotel";
        };
    }

    private static boolean luhn(String n) {
        int sum = 0;
        for (int i = 0; i < n.length(); i++) {
            int v = n.charAt(n.length() - 1 - i) - '0';
            if (i % 2 == 1) v = v * 2 > 9 ? v * 2 - 9 : v * 2;
            sum += v;
        }
        return sum % 10 == 0;
    }
}
