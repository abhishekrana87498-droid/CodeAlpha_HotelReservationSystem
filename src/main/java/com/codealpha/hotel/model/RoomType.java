package com.codealpha.hotel.model;

public enum RoomType {
    STANDARD("Standard", 2500, 2), DELUXE("Deluxe", 4000, 3), SUITE("Suite", 7500, 4);

    public final String label;
    public final long rate;   // rupees per night
    public final int guests;

    RoomType(String label, long rate, int guests) {
        this.label = label; this.rate = rate; this.guests = guests;
    }

    @Override public String toString() { return label; }
}
