package com.codealpha.hotel.service;

import com.codealpha.hotel.config.ConnectionProvider;
import com.codealpha.hotel.dao.BookingDao;
import com.codealpha.hotel.dao.PaymentDao;
import com.codealpha.hotel.dao.RoomDao;
import com.codealpha.hotel.model.Booking;
import com.codealpha.hotel.model.BookingStatus;
import com.codealpha.hotel.model.BookingView;
import com.codealpha.hotel.model.Payment;
import com.codealpha.hotel.model.PaymentMethod;
import com.codealpha.hotel.model.PaymentStatus;
import com.codealpha.hotel.model.Room;
import com.codealpha.hotel.model.User;
import com.codealpha.hotel.util.DateUtil;
import com.codealpha.hotel.util.ExcelExporter;
import com.codealpha.hotel.util.InputValidator;
import com.codealpha.hotel.util.LuhnValidator;
import com.codealpha.hotel.util.MoneyUtil;

import java.io.IOException;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public class BookingService {

    public record CancellationResult(BookingView booking, String refundMessage) {
    }

    private static final String CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final ConnectionProvider provider;
    private final BookingDao bookingDao;
    private final RoomDao roomDao;
    private final PaymentDao paymentDao;
    private final AuditService auditService;

    public BookingService(
        ConnectionProvider provider,
        BookingDao bookingDao,
        RoomDao roomDao,
        PaymentDao paymentDao,
        AuditService auditService
    ) {
        this.provider = provider;
        this.bookingDao = bookingDao;
        this.roomDao = roomDao;
        this.paymentDao = paymentDao;
        this.auditService = auditService;
    }

    public BookingView createBooking(
        User actor,
        long roomId,
        LocalDate checkIn,
        LocalDate checkOut,
        PaymentMethod paymentMethod,
        String paymentCredential
    ) {
        AuditService.requireAuthenticated(actor);
        if (checkIn == null || checkOut == null) {
            throw new ValidationException("Check-in and check-out dates are required");
        }
        if (checkIn.isBefore(DateUtil.today())) {
            throw new ValidationException("Check-in date cannot be in the past");
        }
        int nights;
        try {
            nights = DateUtil.nightsBetween(checkIn, checkOut);
        } catch (IllegalArgumentException ex) {
            throw new ValidationException(ex.getMessage(), ex);
        }
        if (paymentMethod == null) {
            throw new ValidationException("Payment method is required");
        }

        String maskedReference;
        PaymentStatus initialPaymentStatus;
        String nowIso = DateUtil.nowIso();
        String paidAt;

        switch (paymentMethod) {
            case CARD -> {
                if (!LuhnValidator.isValid(paymentCredential)) {
                    throw new ValidationException("Invalid card number (failed Luhn check)");
                }
                maskedReference = LuhnValidator.maskCardNumber(paymentCredential);
                initialPaymentStatus = PaymentStatus.PAID;
                paidAt = nowIso;
            }
            case UPI -> {
                try {
                    maskedReference = InputValidator.requireUpiId(paymentCredential);
                } catch (IllegalArgumentException ex) {
                    throw new ValidationException(ex.getMessage(), ex);
                }
                initialPaymentStatus = PaymentStatus.PAID;
                paidAt = nowIso;
            }
            case PAY_AT_HOTEL -> {
                maskedReference = "HOTEL-DESK";
                initialPaymentStatus = PaymentStatus.PENDING;
                paidAt = null;
            }
            default -> throw new ValidationException("Unsupported payment method");
        }

        String checkInIso = DateUtil.formatIso(checkIn);
        String checkOutIso = DateUtil.formatIso(checkOut);

        try {
            return provider.inTransaction(conn -> {
                Room room = roomDao.findById(conn, roomId)
                    .orElseThrow(() -> new ValidationException("Selected room does not exist"));
                if (!room.active()) {
                    throw new ValidationException("Room " + room.number() + " is currently unavailable");
                }
                if (bookingDao.hasOverlappingBooking(conn, roomId, checkInIso, checkOutIso)) {
                    throw new ValidationException(
                        "Room " + room.number() + " is already booked for the selected dates. Please choose another room or date range."
                    );
                }

                long totalAmount;
                try {
                    totalAmount = Math.multiplyExact(room.pricePerNight(), nights);
                } catch (ArithmeticException ex) {
                    throw new ValidationException("Booking amount exceeds maximum supported limit");
                }

                String bookingCode = generateBookingCode();
                Booking booking = new Booking(
                    0L,
                    bookingCode,
                    actor.id(),
                    roomId,
                    checkInIso,
                    checkOutIso,
                    nights,
                    totalAmount,
                    BookingStatus.CONFIRMED,
                    nowIso,
                    null
                );
                long bookingId = bookingDao.insert(conn, booking);

                Payment payment = new Payment(
                    0L,
                    bookingId,
                    paymentMethod,
                    maskedReference,
                    totalAmount,
                    initialPaymentStatus,
                    paidAt
                );
                paymentDao.insert(conn, payment);

                auditService.log(
                    conn,
                    actor,
                    "CREATE_BOOKING",
                    "BOOKING",
                    bookingId,
                    "Booked room " + room.number() + " (" + checkInIso + " to " + checkOutIso + "), code=" + bookingCode
                );

                return bookingDao.findViewById(conn, bookingId)
                    .orElseThrow(() -> new ServiceException("Failed to load created booking"));
            });
        } catch (SQLException e) {
            throw new ServiceException("Failed to create booking", e);
        }
    }

    public List<BookingView> getMyBookings(User actor) {
        AuditService.requireAuthenticated(actor);
        try {
            return provider.inReadOnly(conn -> bookingDao.findViewsByUser(conn, actor.id()));
        } catch (SQLException e) {
            throw new ServiceException("Failed to load your bookings", e);
        }
    }

    public Optional<BookingView> getUpcomingStay(User actor) {
        AuditService.requireAuthenticated(actor);
        try {
            return provider.inReadOnly(conn -> bookingDao.findUpcomingByUser(conn, actor.id(), DateUtil.todayIso()));
        } catch (SQLException e) {
            throw new ServiceException("Failed to load upcoming stay", e);
        }
    }

    public BookingView getBookingForView(User actor, long bookingId) {
        AuditService.requireAuthenticated(actor);
        try {
            BookingView bv = provider.inReadOnly(conn -> bookingDao.findViewById(conn, bookingId))
                .orElseThrow(() -> new ValidationException("Booking not found"));
            if (!actor.isAdmin() && bv.userId() != actor.id()) {
                throw new AuthorizationException("You are not authorized to access this booking");
            }
            return bv;
        } catch (SQLException e) {
            throw new ServiceException("Failed to load booking", e);
        }
    }

    public CancellationResult cancelBooking(User actor, long bookingId) {
        AuditService.requireAuthenticated(actor);
        try {
            return provider.inTransaction(conn -> {
                BookingView bv = bookingDao.findViewById(conn, bookingId)
                    .orElseThrow(() -> new ValidationException("Booking not found"));
                if (!actor.isAdmin() && bv.userId() != actor.id()) {
                    throw new AuthorizationException("You can only cancel your own bookings");
                }
                if (bv.status() != BookingStatus.CONFIRMED) {
                    throw new ValidationException(
                        "Only CONFIRMED bookings can be cancelled (current status: " + bv.status() + ")"
                    );
                }

                String nowIso = DateUtil.nowIso();
                bookingDao.updateStatus(conn, bookingId, BookingStatus.CANCELLED, nowIso);

                String refundMessage;
                if (bv.paymentStatus() == PaymentStatus.PAID) {
                    paymentDao.updateStatus(conn, bookingId, PaymentStatus.REFUNDED, null);
                    refundMessage = "Refund of " + MoneyUtil.formatPaise(bv.amount())
                        + " initiated to " + bv.maskedReference() + ".";
                } else {
                    refundMessage = "Pay-at-hotel reservation cancelled; no payment was charged.";
                }

                auditService.log(
                    conn,
                    actor,
                    "CANCEL_BOOKING",
                    "BOOKING",
                    bookingId,
                    "Cancelled booking " + bv.bookingCode() + " (" + refundMessage + ")"
                );

                BookingView updated = bookingDao.findViewById(conn, bookingId)
                    .orElseThrow(() -> new ServiceException("Failed to reload cancelled booking"));
                return new CancellationResult(updated, refundMessage);
            });
        } catch (SQLException e) {
            throw new ServiceException("Failed to cancel booking", e);
        }
    }

    public BookingView checkInBooking(User actor, long bookingId) {
        AuditService.requireAdmin(actor);
        try {
            return provider.inTransaction(conn -> {
                BookingView bv = bookingDao.findViewById(conn, bookingId)
                    .orElseThrow(() -> new ValidationException("Booking not found"));
                if (bv.status() != BookingStatus.CONFIRMED) {
                    throw new ValidationException("Only CONFIRMED bookings can be checked in");
                }
                bookingDao.updateStatus(conn, bookingId, BookingStatus.CHECKED_IN, null);
                auditService.log(conn, actor, "CHECK_IN", "BOOKING", bookingId, "Checked in " + bv.bookingCode());
                return bookingDao.findViewById(conn, bookingId)
                    .orElseThrow(() -> new ServiceException("Failed to reload booking"));
            });
        } catch (SQLException e) {
            throw new ServiceException("Failed to check in booking", e);
        }
    }

    public BookingView checkOutBooking(User actor, long bookingId) {
        AuditService.requireAdmin(actor);
        try {
            return provider.inTransaction(conn -> {
                BookingView bv = bookingDao.findViewById(conn, bookingId)
                    .orElseThrow(() -> new ValidationException("Booking not found"));
                if (bv.status() != BookingStatus.CHECKED_IN) {
                    throw new ValidationException("Only CHECKED_IN bookings can be checked out");
                }
                String nowIso = DateUtil.nowIso();
                bookingDao.updateStatus(conn, bookingId, BookingStatus.CHECKED_OUT, null);
                if (bv.paymentStatus() == PaymentStatus.PENDING) {
                    paymentDao.updateStatus(conn, bookingId, PaymentStatus.PAID, nowIso);
                }
                auditService.log(conn, actor, "CHECK_OUT", "BOOKING", bookingId, "Checked out " + bv.bookingCode());
                return bookingDao.findViewById(conn, bookingId)
                    .orElseThrow(() -> new ServiceException("Failed to reload booking"));
            });
        } catch (SQLException e) {
            throw new ServiceException("Failed to check out booking", e);
        }
    }

    public List<BookingView> searchBookingsForAdmin(
        User actor,
        String query,
        BookingStatus status,
        LocalDate fromDate,
        LocalDate toDate,
        Long roomId
    ) {
        AuditService.requireAdmin(actor);
        String fromIso = fromDate != null ? DateUtil.formatIso(fromDate) : null;
        String toIso = toDate != null ? DateUtil.formatIso(toDate) : null;
        try {
            return provider.inReadOnly(conn -> bookingDao.searchViews(conn, query, status, fromIso, toIso, roomId));
        } catch (SQLException e) {
            throw new ServiceException("Failed to search bookings", e);
        }
    }

    public List<BookingView> getBookingsForCustomer(User actor, long customerId) {
        AuditService.requireAuthenticated(actor);
        if (!actor.isAdmin() && actor.id() != customerId) {
            throw new AuthorizationException("You cannot view another customer's booking history");
        }
        try {
            return provider.inReadOnly(conn -> bookingDao.findViewsByUser(conn, customerId));
        } catch (SQLException e) {
            throw new ServiceException("Failed to load customer bookings", e);
        }
    }

    public Path exportReceiptExcel(User actor, long bookingId, Path outputPath) {
        BookingView bv = getBookingForView(actor, bookingId);
        try {
            ExcelExporter.exportBookingReceipt(bv, outputPath);
            return outputPath;
        } catch (IOException e) {
            throw new ServiceException("Failed to write receipt Excel file", e);
        }
    }

    private static String generateBookingCode() {
        StringBuilder sb = new StringBuilder("CA-");
        for (int i = 0; i < 8; i++) {
            sb.append(CODE_CHARS.charAt(RANDOM.nextInt(CODE_CHARS.length())));
        }
        return sb.toString();
    }
}