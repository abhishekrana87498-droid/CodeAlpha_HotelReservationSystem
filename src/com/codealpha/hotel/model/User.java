package com.codealpha.hotel.model;

public record User(
    long id,
    String username,
    String fullName,
    String email,
    String phone,
    Role role,
    String passwordHash,
    String salt,
    boolean active,
    boolean mustChangePassword,
    int failedAttempts,
    String lockedUntil,
    String createdAt
) {
    public boolean isAdmin() {
        return role == Role.ADMIN;
    }

    public boolean isCustomer() {
        return role == Role.CUSTOMER;
    }
}