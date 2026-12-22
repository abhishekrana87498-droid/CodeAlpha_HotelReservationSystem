package com.codealpha.hotel.model;

public record Payment(
    long id,
    long bookingId,
    PaymentMethod method,
    String maskedReference,
    long amount,
    PaymentStatus status,
    String paidAt
) {
}