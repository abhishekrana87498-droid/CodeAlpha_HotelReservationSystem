package com.codealpha.hotel.controller;

import com.codealpha.hotel.model.BookingView;
import com.codealpha.hotel.model.PaymentMethod;
import com.codealpha.hotel.model.Room;
import com.codealpha.hotel.model.User;
import com.codealpha.hotel.service.AuthService;
import com.codealpha.hotel.service.BookingService;
import com.codealpha.hotel.service.CustomerService;
import com.codealpha.hotel.service.RoomService;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public class CustomerController {

    private final SessionContext session;
    private final RoomService roomService;
    private final BookingService bookingService;
    private final CustomerService customerService;
    private final AuthService authService;

    public CustomerController(
        SessionContext session,
        RoomService roomService,
        BookingService bookingService,
        CustomerService customerService,
        AuthService authService
    ) {
        this.session = session;
        this.roomService = roomService;
        this.bookingService = bookingService;
        this.customerService = customerService;
        this.authService = authService;
    }

    public User getCurrentUser() {
        return session.getCurrentUser();
    }

    public Optional<BookingView> getUpcomingStay() {
        return bookingService.getUpcomingStay(session.getCurrentUser());
    }

    public List<String> getActiveCategories() {
        return roomService.listActiveCategories();
    }

    public List<Room> findAvailableRooms(LocalDate checkIn, LocalDate checkOut, String category, Integer minCapacity) {
        return roomService.findAvailableRooms(checkIn, checkOut, category, minCapacity);
    }

    public BookingView createBooking(
        long roomId,
        LocalDate checkIn,
        LocalDate checkOut,
        PaymentMethod paymentMethod,
        String paymentCredential
    ) {
        return bookingService.createBooking(
            session.getCurrentUser(),
            roomId,
            checkIn,
            checkOut,
            paymentMethod,
            paymentCredential
        );
    }

    public List<BookingView> getMyBookings() {
        return bookingService.getMyBookings(session.getCurrentUser());
    }

    public BookingService.CancellationResult cancelBooking(long bookingId) {
        return bookingService.cancelBooking(session.getCurrentUser(), bookingId);
    }

    public Path exportReceiptExcel(long bookingId, Path outputPath) {
        return bookingService.exportReceiptExcel(session.getCurrentUser(), bookingId, outputPath);
    }

    public User updateProfile(String fullName, String email, String phone) {
        User updated = customerService.updateOwnProfile(session.getCurrentUser(), fullName, email, phone);
        session.setCurrentUser(updated);
        return updated;
    }

    public User changePassword(char[] currentPassword, char[] newPassword) {
        User updated = authService.changePassword(session.getCurrentUser(), currentPassword, newPassword);
        session.setCurrentUser(updated);
        return updated;
    }

    public void logout() {
        session.clear();
    }
}