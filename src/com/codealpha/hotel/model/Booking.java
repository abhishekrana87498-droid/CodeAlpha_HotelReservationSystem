package com.codealpha.hotel.model;

public record Booking(
    long id,
    String bookingCode,
    long userId,
    long roomId,
    String checkIn,
    String checkOut,
    int nights,
    long amount,
    BookingStatus status,
    String createdAt,
    String cancelledAt
) {
}