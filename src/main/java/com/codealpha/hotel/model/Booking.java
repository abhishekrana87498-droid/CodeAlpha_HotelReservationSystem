package com.codealpha.hotel.model;

import java.time.LocalDate;

public record Booking(String id, int room, String guest, String phone, LocalDate checkIn,
                      LocalDate checkOut, long amount, String payment, boolean cancelled) {

    public Booking cancel() {
        return new Booking(id, room, guest, phone, checkIn, checkOut, amount, payment, true);
    }

    public String status() { return cancelled ? "Cancelled" : "Confirmed"; }

    /** True if this active booking clashes with [in, out). Check-out day is free again. */
    public boolean overlaps(LocalDate in, LocalDate out) {
        return !cancelled && in.isBefore(checkOut) && checkIn.isBefore(out);
    }
}
