package com.codealpha.hotel.model;

public record Room(
    long id,
    String number,
    String category,
    long pricePerNight,
    int capacity,
    int floor,
    String description,
    boolean active
) {
}