package com.codealpha.hotel.dao;

import com.codealpha.hotel.model.Booking;
import com.codealpha.hotel.model.BookingStatus;
import com.codealpha.hotel.model.BookingView;
import com.codealpha.hotel.model.CategoryCount;
import com.codealpha.hotel.model.DailyRevenue;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public interface BookingDao {
    long insert(Connection conn, Booking booking) throws SQLException;
    Optional<Booking> findById(Connection conn, long id) throws SQLException;
    Optional<BookingView> findViewById(Connection conn, long id) throws SQLException;
    Optional<BookingView> findViewByCode(Connection conn, String bookingCode) throws SQLException;
    boolean hasOverlappingBooking(Connection conn, long roomId, String checkIn, String checkOut) throws SQLException;
    boolean hasFutureActiveBookingsForRoom(Connection conn, long roomId, String fromDate) throws SQLException;
    boolean hasAnyBookingsForRoom(Connection conn, long roomId) throws SQLException;
    List<BookingView> findViewsByUser(Connection conn, long userId) throws SQLException;
    Optional<BookingView> findUpcomingByUser(Connection conn, long userId, String todayIso) throws SQLException;
    List<BookingView> searchViews(Connection conn, String query, BookingStatus status, String fromDate, String toDate, Long roomId) throws SQLException;
    void updateStatus(Connection conn, long bookingId, BookingStatus status, String cancelledAt) throws SQLException;
    int countOccupiedRoomsOnDate(Connection conn, String dateIso) throws SQLException;
    int countCheckInsOnDate(Connection conn, String dateIso) throws SQLException;
    int countCheckOutsOnDate(Connection conn, String dateIso) throws SQLException;
    int countActiveBookings(Connection conn) throws SQLException;
    long sumRevenueInCreatedRange(Connection conn, String fromDateIso, String toDateIso) throws SQLException;
    List<DailyRevenue> findDailyRevenue(Connection conn, String fromDateIso, String toDateIso) throws SQLException;
    List<CategoryCount> findBookingCountsByCategory(Connection conn) throws SQLException;
}