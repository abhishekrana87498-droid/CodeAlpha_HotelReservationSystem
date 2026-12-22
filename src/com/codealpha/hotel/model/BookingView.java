package com.codealpha.hotel.model;

public record BookingView(
    long bookingId,
    String bookingCode,
    long userId,
    String customerUsername,
    String customerName,
    String customerEmail,
    String customerPhone,
    long roomId,
    String roomNumber,
    String roomCategory,
    int roomFloor,
    long pricePerNight,
    String checkIn,
    String checkOut,
    int nights,
    long amount,
    BookingStatus status,
    String createdAt,
    String cancelledAt,
    PaymentMethod paymentMethod,
    String maskedReference,
    PaymentStatus paymentStatus,
    String paidAt
) {
}