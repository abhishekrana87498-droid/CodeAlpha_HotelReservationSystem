package com.codealpha.hotel.model;

public enum BookingStatus {
    CONFIRMED,
    CANCELLED,
    CHECKED_IN,
    CHECKED_OUT;

    public boolean occupiesInventory() {
        return this == CONFIRMED || this == CHECKED_IN;
    }

    public boolean countsAsRevenue() {
        return this != CANCELLED;
    }
}