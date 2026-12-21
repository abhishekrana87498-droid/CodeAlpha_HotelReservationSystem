package com.codealpha.hotel.service;

import com.codealpha.hotel.dao.BookingDao;
import com.codealpha.hotel.model.*;
import java.io.IOException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;

public class HotelService {
    private final BookingDao dao;
    private final List<Room> rooms = new ArrayList<>();
    private final List<Booking> bookings;

    public HotelService(BookingDao dao) throws IOException {
        this.dao = dao;
        bookings = dao.load();
        for (int n = 101; n <= 104; n++) rooms.add(new Room(n, RoomType.STANDARD));
        for (int n = 201; n <= 203; n++) rooms.add(new Room(n, RoomType.DELUXE));
        for (int n = 301; n <= 302; n++) rooms.add(new Room(n, RoomType.SUITE));
    }

    /** type == null means all categories. */
    public List<Room> search(RoomType type, LocalDate in, LocalDate out) {
        if (in.isBefore(LocalDate.now())) throw new IllegalArgumentException("Check-in cannot be in the past");
        if (!out.isAfter(in)) throw new IllegalArgumentException("Check-out must be after check-in");
        return rooms.stream()
                .filter(r -> type == null || r.type() == type)
                .filter(r -> bookings.stream().noneMatch(b -> b.room() == r.number() && b.overlaps(in, out)))
                .toList();
    }

    public Room room(int number) {
        return rooms.stream().filter(r -> r.number() == number).findFirst().orElseThrow();
    }

    public long quote(Room r, LocalDate in, LocalDate out) {
        return ChronoUnit.DAYS.between(in, out) * r.type().rate;
    }

    public Booking book(Room r, String guest, String phone, LocalDate in, LocalDate out,
                        PaymentService.Method method, String detail) throws IOException {
        if (!guest.matches("[\\p{L} .'-]{2,40}")) throw new IllegalArgumentException("Enter a valid name");
        if (!phone.matches("\\d{10}")) throw new IllegalArgumentException("Phone must be 10 digits");
        if (!search(null, in, out).contains(r)) throw new IllegalArgumentException("Room is not available");
        Booking b = new Booking(UUID.randomUUID().toString().substring(0, 8).toUpperCase(), r.number(),
                guest, phone, in, out, quote(r, in, out), PaymentService.pay(method, detail), false);
        bookings.add(b);
        try { dao.save(bookings); }
        catch (IOException e) { bookings.remove(b); throw e; }
        return b;
    }

    public void cancel(String id) throws IOException {
        for (int i = 0; i < bookings.size(); i++) {
            Booking old = bookings.get(i);
            if (!old.id().equals(id)) continue;
            if (old.cancelled()) throw new IllegalArgumentException("Already cancelled");
            bookings.set(i, old.cancel());
            try { dao.save(bookings); }
            catch (IOException e) { bookings.set(i, old); throw e; }
            return;
        }
        throw new IllegalArgumentException("Booking not found");
    }

    public List<Booking> bookings() { return List.copyOf(bookings); }

    public long availableToday() {
        return search(null, LocalDate.now(), LocalDate.now().plusDays(1)).size();
    }
}
