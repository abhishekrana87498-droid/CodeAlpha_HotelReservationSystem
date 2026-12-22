package com.codealpha.hotel.controller;

import com.codealpha.hotel.model.AuditEntry;
import com.codealpha.hotel.model.BookingStatus;
import com.codealpha.hotel.model.BookingView;
import com.codealpha.hotel.model.CategoryCount;
import com.codealpha.hotel.model.DailyRevenue;
import com.codealpha.hotel.model.DashboardStats;
import com.codealpha.hotel.model.Room;
import com.codealpha.hotel.model.User;
import com.codealpha.hotel.service.AuditService;
import com.codealpha.hotel.service.BookingService;
import com.codealpha.hotel.service.CustomerService;
import com.codealpha.hotel.service.ReportService;
import com.codealpha.hotel.service.RoomService;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

public class AdminController {

    private final SessionContext session;
    private final RoomService roomService;
    private final BookingService bookingService;
    private final CustomerService customerService;
    private final ReportService reportService;
    private final AuditService auditService;

    public AdminController(
        SessionContext session,
        RoomService roomService,
        BookingService bookingService,
        CustomerService customerService,
        ReportService reportService,
        AuditService auditService
    ) {
        this.session = session;
        this.roomService = roomService;
        this.bookingService = bookingService;
        this.customerService = customerService;
        this.reportService = reportService;
        this.auditService = auditService;
    }

    public User getCurrentUser() {
        return session.getCurrentUser();
    }

    public DashboardStats getDashboardStats() {
        return reportService.getDashboardStats(session.getCurrentUser());
    }

    public List<DailyRevenue> getDailyRevenueLast30Days() {
        return reportService.getDailyRevenueLast30Days(session.getCurrentUser());
    }

    public List<CategoryCount> getCategoryDistribution() {
        return reportService.getCategoryDistribution(session.getCurrentUser());
    }

    public List<Room> listAllRooms() {
        return roomService.listAllRoomsForAdmin(session.getCurrentUser());
    }

    public Room createRoom(
        String number,
        String category,
        long pricePerNightPaise,
        int capacity,
        int floor,
        String description
    ) {
        return roomService.createRoom(
            session.getCurrentUser(),
            number,
            category,
            pricePerNightPaise,
            capacity,
            floor,
            description
        );
    }

    public Room updateRoom(
        long roomId,
        String number,
        String category,
        long pricePerNightPaise,
        int capacity,
        int floor,
        String description,
        boolean active
    ) {
        return roomService.updateRoom(
            session.getCurrentUser(),
            roomId,
            number,
            category,
            pricePerNightPaise,
            capacity,
            floor,
            description,
            active
        );
    }

    public void setRoomActive(long roomId, boolean active) {
        roomService.setRoomActive(session.getCurrentUser(), roomId, active);
    }

    public void deleteRoom(long roomId) {
        roomService.deleteRoom(session.getCurrentUser(), roomId);
    }

    public List<BookingView> searchBookings(
        String query,
        BookingStatus status,
        LocalDate fromDate,
        LocalDate toDate,
        Long roomId
    ) {
        return bookingService.searchBookingsForAdmin(
            session.getCurrentUser(),
            query,
            status,
            fromDate,
            toDate,
            roomId
        );
    }

    public BookingView checkIn(long bookingId) {
        return bookingService.checkInBooking(session.getCurrentUser(), bookingId);
    }

    public BookingView checkOut(long bookingId) {
        return bookingService.checkOutBooking(session.getCurrentUser(), bookingId);
    }

    public BookingService.CancellationResult cancelBooking(long bookingId) {
        return bookingService.cancelBooking(session.getCurrentUser(), bookingId);
    }

    public List<User> listCustomers(String searchQuery) {
        return customerService.listCustomers(session.getCurrentUser(), searchQuery);
    }

    public void setCustomerActive(long customerId, boolean active) {
        customerService.setCustomerActive(session.getCurrentUser(), customerId, active);
    }

    public List<BookingView> getCustomerBookings(long customerId) {
        return bookingService.getBookingsForCustomer(session.getCurrentUser(), customerId);
    }

    public List<BookingView> getReportBookings(LocalDate fromDate, LocalDate toDate) {
        return reportService.getBookingsForReport(session.getCurrentUser(), fromDate, toDate);
    }

    public ReportService.OccupancySummary getOccupancySummary() {
        return reportService.getOccupancySummary(session.getCurrentUser());
    }

    public Path exportBookingsExcel(LocalDate fromDate, LocalDate toDate, Path outputPath) {
        return reportService.exportBookingsExcel(session.getCurrentUser(), fromDate, toDate, outputPath);
    }

    public List<AuditEntry> searchAuditLogs(String actionFilter, String entityFilter, String query, int limit) {
        return auditService.searchLogs(session.getCurrentUser(), actionFilter, entityFilter, query, limit);
    }

    public void logout() {
        session.clear();
    }
}