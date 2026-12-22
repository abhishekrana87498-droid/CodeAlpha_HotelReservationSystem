package com.codealpha.hotel.service;

import com.codealpha.hotel.config.ConnectionProvider;
import com.codealpha.hotel.dao.BookingDao;
import com.codealpha.hotel.dao.RoomDao;
import com.codealpha.hotel.model.Room;
import com.codealpha.hotel.model.User;
import com.codealpha.hotel.util.DateUtil;
import com.codealpha.hotel.util.InputValidator;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public class RoomService {

    private final ConnectionProvider provider;
    private final RoomDao roomDao;
    private final BookingDao bookingDao;
    private final AuditService auditService;

    public RoomService(
        ConnectionProvider provider,
        RoomDao roomDao,
        BookingDao bookingDao,
        AuditService auditService
    ) {
        this.provider = provider;
        this.roomDao = roomDao;
        this.bookingDao = bookingDao;
        this.auditService = auditService;
    }

    public List<Room> findAvailableRooms(
        LocalDate checkIn,
        LocalDate checkOut,
        String category,
        Integer minCapacity
    ) {
        validateDateRange(checkIn, checkOut);
        try {
            return provider.inReadOnly(conn -> roomDao.findAvailableRooms(
                conn,
                DateUtil.formatIso(checkIn),
                DateUtil.formatIso(checkOut),
                category,
                minCapacity
            ));
        } catch (SQLException e) {
            throw new ServiceException("Failed to query available rooms", e);
        }
    }

    public List<String> listActiveCategories() {
        try {
            return provider.inReadOnly(roomDao::findDistinctCategories);
        } catch (SQLException e) {
            throw new ServiceException("Failed to load room categories", e);
        }
    }

    public List<Room> listAllRoomsForAdmin(User actor) {
        AuditService.requireAdmin(actor);
        try {
            return provider.inReadOnly(conn -> roomDao.findAll(conn, true));
        } catch (SQLException e) {
            throw new ServiceException("Failed to list rooms", e);
        }
    }

    public Room createRoom(
        User actor,
        String number,
        String category,
        long pricePerNightPaise,
        int capacity,
        int floor,
        String description
    ) {
        AuditService.requireAdmin(actor);
        ValidatedRoom valid = validateRoomFields(number, category, pricePerNightPaise, capacity, floor, description);
        try {
            return provider.inTransaction(conn -> {
                if (roomDao.findByNumber(conn, valid.number()).isPresent()) {
                    throw new ValidationException("Room number '" + valid.number() + "' already exists");
                }
                Room toInsert = new Room(
                    0L,
                    valid.number(),
                    valid.category(),
                    valid.pricePerNightPaise(),
                    valid.capacity(),
                    valid.floor(),
                    valid.description(),
                    true
                );
                long id = roomDao.insert(conn, toInsert);
                Room created = roomDao.findById(conn, id)
                    .orElseThrow(() -> new ServiceException("Failed to load newly created room"));
                auditService.log(
                    conn,
                    actor,
                    "CREATE_ROOM",
                    "ROOM",
                    id,
                    "Created room " + created.number() + " (" + created.category() + ")"
                );
                return created;
            });
        } catch (SQLException e) {
            throw new ServiceException("Failed to create room", e);
        }
    }

    public Room updateRoom(
        User actor,
        long roomId,
        String number,
        String category,
        long pricePerNightPaise,
        int capacity,
        int floor,
        String description,
        boolean active
    ) {
        AuditService.requireAdmin(actor);
        ValidatedRoom valid = validateRoomFields(number, category, pricePerNightPaise, capacity, floor, description);
        try {
            return provider.inTransaction(conn -> {
                roomDao.findById(conn, roomId)
                    .orElseThrow(() -> new ValidationException("Room not found"));

                Optional<Room> conflict = roomDao.findByNumber(conn, valid.number());
                if (conflict.isPresent() && conflict.get().id() != roomId) {
                    throw new ValidationException("Another room already uses number '" + valid.number() + "'");
                }

                Room updated = new Room(
                    roomId,
                    valid.number(),
                    valid.category(),
                    valid.pricePerNightPaise(),
                    valid.capacity(),
                    valid.floor(),
                    valid.description(),
                    active
                );
                roomDao.update(conn, updated);
                auditService.log(
                    conn,
                    actor,
                    "UPDATE_ROOM",
                    "ROOM",
                    roomId,
                    "Updated room " + updated.number() + " (active=" + active + ")"
                );
                return updated;
            });
        } catch (SQLException e) {
            throw new ServiceException("Failed to update room", e);
        }
    }

    public void setRoomActive(User actor, long roomId, boolean active) {
        AuditService.requireAdmin(actor);
        try {
            provider.inTransactionVoid(conn -> {
                Room room = roomDao.findById(conn, roomId)
                    .orElseThrow(() -> new ValidationException("Room not found"));
                roomDao.setActive(conn, roomId, active);
                auditService.log(
                    conn,
                    actor,
                    active ? "ACTIVATE_ROOM" : "DEACTIVATE_ROOM",
                    "ROOM",
                    roomId,
                    (active ? "Activated" : "Deactivated") + " room " + room.number()
                );
            });
        } catch (SQLException e) {
            throw new ServiceException("Failed to change room status", e);
        }
    }

    public void deleteRoom(User actor, long roomId) {
        AuditService.requireAdmin(actor);
        try {
            provider.inTransactionVoid(conn -> {
                Room room = roomDao.findById(conn, roomId)
                    .orElseThrow(() -> new ValidationException("Room not found"));
                if (bookingDao.hasFutureActiveBookingsForRoom(conn, roomId, DateUtil.todayIso())) {
                    throw new ValidationException(
                        "Room " + room.number() + " has active or future bookings and cannot be deleted; deactivate it instead."
                    );
                }
                if (bookingDao.hasAnyBookingsForRoom(conn, roomId)) {
                    throw new ValidationException(
                        "Room " + room.number() + " has historical booking records and cannot be deleted; deactivate it instead."
                    );
                }
                roomDao.delete(conn, roomId);
                auditService.log(conn, actor, "DELETE_ROOM", "ROOM", roomId, "Deleted room " + room.number());
            });
        } catch (SQLException e) {
            throw new ServiceException("Failed to delete room", e);
        }
    }

    private static void validateDateRange(LocalDate checkIn, LocalDate checkOut) {
        if (checkIn == null || checkOut == null) {
            throw new ValidationException("Check-in and check-out dates are required");
        }
        if (checkIn.isBefore(DateUtil.today())) {
            throw new ValidationException("Check-in date cannot be in the past");
        }
        if (!checkOut.isAfter(checkIn)) {
            throw new ValidationException("Check-out date must be after check-in date");
        }
    }

    private record ValidatedRoom(
        String number,
        String category,
        long pricePerNightPaise,
        int capacity,
        int floor,
        String description
    ) {
    }

    private static ValidatedRoom validateRoomFields(
        String number,
        String category,
        long pricePerNightPaise,
        int capacity,
        int floor,
        String description
    ) {
        try {
            String validNumber = InputValidator.requireRoomNumber(number);
            String validCategory = InputValidator.requireCategory(category);
            if (pricePerNightPaise <= 0) {
                throw new ValidationException("Price per night must be greater than zero");
            }
            if (capacity <= 0 || capacity > 12) {
                throw new ValidationException("Room capacity must be between 1 and 12 guests");
            }
            if (floor < 0 || floor > 100) {
                throw new ValidationException("Floor must be between 0 and 100");
            }
            String validDesc = InputValidator.safeTrim(description);
            return new ValidatedRoom(validNumber, validCategory, pricePerNightPaise, capacity, floor, validDesc);
        } catch (IllegalArgumentException ex) {
            throw new ValidationException(ex.getMessage(), ex);
        }
    }
}