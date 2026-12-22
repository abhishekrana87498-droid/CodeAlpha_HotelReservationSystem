package com.codealpha.hotel.model;

public record DashboardStats(
    double occupancyPercent,
    int occupiedRoomsToday,
    int totalActiveRooms,
    int todaysCheckIns,
    int todaysCheckOuts,
    long revenueThisMonthPaise,
    int activeBookings
) {
}