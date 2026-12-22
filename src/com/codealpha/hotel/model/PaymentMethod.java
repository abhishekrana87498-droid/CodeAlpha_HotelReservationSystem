package com.codealpha.hotel.model;

public enum PaymentMethod {
    CARD("Credit / Debit Card"),
    UPI("UPI Instant"),
    PAY_AT_HOTEL("Pay at Hotel");

    private final String displayName;

    PaymentMethod(String displayName) {
        this.displayName = displayName;
    }

    public String displayName() {
        return displayName;
    }
}