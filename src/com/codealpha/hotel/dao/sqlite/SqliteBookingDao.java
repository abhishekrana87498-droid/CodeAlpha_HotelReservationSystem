package com.codealpha.hotel.dao.sqlite;

import com.codealpha.hotel.dao.BookingDao;
import com.codealpha.hotel.model.Booking;
import com.codealpha.hotel.model.BookingStatus;
import com.codealpha.hotel.model.BookingView;
import com.codealpha.hotel.model.CategoryCount;
import com.codealpha.hotel.model.DailyRevenue;
import com.codealpha.hotel.model.PaymentMethod;
import com.codealpha.hotel.model.PaymentStatus;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class SqliteBookingDao implements BookingDao {

    private static final String BASE_VIEW_SQL = """
        SELECT b.id AS booking_id,
               b.booking_code,
               b.user_id,
               u.username AS customer_username,
               u.full_name AS customer_name,
               u.email AS customer_email,
               u.phone AS customer_phone,
               b.room_id,
               r.number AS room_number,
               r.category AS room_category,
               r.floor AS room_floor,
               r.price_per_night,
               b.check_in,
               b.check_out,
               b.nights,
               b.amount,
               b.status,
               b.created_at,
               b.cancelled_at,
               COALESCE(p.method, 'PAY_AT_HOTEL') AS payment_method,
               COALESCE(p.masked_reference, '-') AS masked_reference,
               COALESCE(p.status, 'PENDING') AS payment_status,
               p.paid_at
          FROM bookings b
          JOIN users u ON u.id = b.user_id
          JOIN rooms r ON r.id = b.room_id
          LEFT JOIN payments p ON p.booking_id = b.id
        """;

    @Override
    public long insert(Connection conn, Booking booking) throws SQLException {
        String sql = """
            INSERT INTO bookings (
                booking_code, user_id, room_id, check_in, check_out,
                nights, amount, status, created_at, cancelled_at
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, booking.bookingCode());
            ps.setLong(2, booking.userId());
            ps.setLong(3, booking.roomId());
            ps.setString(4, booking.checkIn());
            ps.setString(5, booking.checkOut());
            ps.setInt(6, booking.nights());
            ps.setLong(7, booking.amount());
            ps.setString(8, booking.status().name());
            ps.setString(9, booking.createdAt());
            ps.setString(10, booking.cancelledAt());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getLong(1);
                }
                throw new SQLException("Failed to retrieve generated booking id");
            }
        }
    }

    @Override
    public Optional<Booking> findById(Connection conn, long id) throws SQLException {
        String sql = "SELECT * FROM bookings WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapBooking(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public Optional<BookingView> findViewById(Connection conn, long id) throws SQLException {
        String sql = BASE_VIEW_SQL + " WHERE b.id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapView(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public Optional<BookingView> findViewByCode(Connection conn, String bookingCode) throws SQLException {
        String sql = BASE_VIEW_SQL + " WHERE b.booking_code = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, bookingCode);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapView(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public boolean hasOverlappingBooking(Connection conn, long roomId, String checkIn, String checkOut) throws SQLException {
        String sql = """
            SELECT 1
              FROM bookings
             WHERE room_id = ?
               AND status IN ('CONFIRMED', 'CHECKED_IN')
               AND check_in < ?
               AND check_out > ?
             LIMIT 1
            """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, roomId);
            ps.setString(2, checkOut);
            ps.setString(3, checkIn);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    @Override
    public boolean hasFutureActiveBookingsForRoom(Connection conn, long roomId, String fromDate) throws SQLException {
        String sql = """
            SELECT 1
              FROM bookings
             WHERE room_id = ?
               AND status IN ('CONFIRMED', 'CHECKED_IN')
               AND check_out > ?
             LIMIT 1
            """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, roomId);
            ps.setString(2, fromDate);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    @Override
    public boolean hasAnyBookingsForRoom(Connection conn, long roomId) throws SQLException {
        String sql = "SELECT 1 FROM bookings WHERE room_id = ? LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, roomId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    @Override
    public List<BookingView> findViewsByUser(Connection conn, long userId) throws SQLException {
        String sql = BASE_VIEW_SQL + " WHERE b.user_id = ? ORDER BY b.created_at DESC, b.id DESC";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            return readViews(ps);
        }
    }

    @Override
    public Optional<BookingView> findUpcomingByUser(Connection conn, long userId, String todayIso) throws SQLException {
        String sql = BASE_VIEW_SQL + """
             WHERE b.user_id = ?
               AND b.status IN ('CONFIRMED', 'CHECKED_IN')
               AND b.check_out >= ?
             ORDER BY b.check_in ASC
             LIMIT 1
            """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            ps.setString(2, todayIso);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapView(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public List<BookingView> searchViews(
        Connection conn,
        String query,
        BookingStatus status,
        String fromDate,
        String toDate,
        Long roomId
    ) throws SQLException {
        StringBuilder sql = new StringBuilder(BASE_VIEW_SQL).append(" WHERE 1=1");
        List<Object> params = new ArrayList<>();

        if (query != null && !query.isBlank()) {
            sql.append(" AND (LOWER(b.booking_code) LIKE ? OR LOWER(u.full_name) LIKE ? OR LOWER(u.username) LIKE ? OR LOWER(r.number) LIKE ?)");
            String pattern = "%" + query.trim().toLowerCase() + "%";
            params.add(pattern);
            params.add(pattern);
            params.add(pattern);
            params.add(pattern);
        }
        if (status != null) {
            sql.append(" AND b.status = ?");
            params.add(status.name());
        }
        if (fromDate != null && !fromDate.isBlank()) {
            sql.append(" AND b.check_out >= ?");
            params.add(fromDate);
        }
        if (toDate != null && !toDate.isBlank()) {
            sql.append(" AND b.check_in <= ?");
            params.add(toDate);
        }
        if (roomId != null) {
            sql.append(" AND b.room_id = ?");
            params.add(roomId);
        }
        sql.append(" ORDER BY b.created_at DESC, b.id DESC");

        try (PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            return readViews(ps);
        }
    }

    @Override
    public void updateStatus(Connection conn, long bookingId, BookingStatus status, String cancelledAt) throws SQLException {
        String sql = "UPDATE bookings SET status = ?, cancelled_at = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setString(2, cancelledAt);
            ps.setLong(3, bookingId);
            ps.executeUpdate();
        }
    }

    @Override
    public int countOccupiedRoomsOnDate(Connection conn, String dateIso) throws SQLException {
        String sql = """
            SELECT COUNT(DISTINCT room_id)
              FROM bookings
             WHERE status IN ('CONFIRMED', 'CHECKED_IN')
               AND check_in <= ?
               AND check_out > ?
            """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, dateIso);
            ps.setString(2, dateIso);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    @Override
    public int countCheckInsOnDate(Connection conn, String dateIso) throws SQLException {
        String sql = "SELECT COUNT(*) FROM bookings WHERE check_in = ? AND status IN ('CONFIRMED', 'CHECKED_IN')";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, dateIso);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    @Override
    public int countCheckOutsOnDate(Connection conn, String dateIso) throws SQLException {
        String sql = "SELECT COUNT(*) FROM bookings WHERE check_out = ? AND status IN ('CHECKED_IN', 'CHECKED_OUT')";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, dateIso);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    @Override
    public int countActiveBookings(Connection conn) throws SQLException {
        String sql = "SELECT COUNT(*) FROM bookings WHERE status IN ('CONFIRMED', 'CHECKED_IN')";
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    @Override
    public long sumRevenueInCreatedRange(Connection conn, String fromDateIso, String toDateIso) throws SQLException {
        String sql = """
            SELECT COALESCE(SUM(amount), 0)
              FROM bookings
             WHERE status != 'CANCELLED'
               AND substr(created_at, 1, 10) >= ?
               AND substr(created_at, 1, 10) <= ?
            """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, fromDateIso);
            ps.setString(2, toDateIso);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0L;
            }
        }
    }

    @Override
    public List<DailyRevenue> findDailyRevenue(Connection conn, String fromDateIso, String toDateIso) throws SQLException {
        String sql = """
            SELECT substr(created_at, 1, 10) AS day,
                   COALESCE(SUM(amount), 0) AS total
              FROM bookings
             WHERE status != 'CANCELLED'
               AND substr(created_at, 1, 10) >= ?
               AND substr(created_at, 1, 10) <= ?
             GROUP BY day
             ORDER BY day ASC
            """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, fromDateIso);
            ps.setString(2, toDateIso);
            List<DailyRevenue> list = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new DailyRevenue(rs.getString("day"), rs.getLong("total")));
                }
            }
            return list;
        }
    }

    @Override
    public List<CategoryCount> findBookingCountsByCategory(Connection conn) throws SQLException {
        String sql = """
            SELECT r.category, COUNT(*) AS cnt
              FROM bookings b
              JOIN rooms r ON r.id = b.room_id
             WHERE b.status != 'CANCELLED'
             GROUP BY r.category
             ORDER BY cnt DESC
            """;
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<CategoryCount> list = new ArrayList<>();
            while (rs.next()) {
                list.add(new CategoryCount(rs.getString("category"), rs.getInt("cnt")));
            }
            return list;
        }
    }

    private static List<BookingView> readViews(PreparedStatement ps) throws SQLException {
        List<BookingView> list = new ArrayList<>();
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapView(rs));
            }
        }
        return list;
    }

    private static Booking mapBooking(ResultSet rs) throws SQLException {
        return new Booking(
            rs.getLong("id"),
            rs.getString("booking_code"),
            rs.getLong("user_id"),
            rs.getLong("room_id"),
            rs.getString("check_in"),
            rs.getString("check_out"),
            rs.getInt("nights"),
            rs.getLong("amount"),
            BookingStatus.valueOf(rs.getString("status")),
            rs.getString("created_at"),
            rs.getString("cancelled_at")
        );
    }

    private static BookingView mapView(ResultSet rs) throws SQLException {
        return new BookingView(
            rs.getLong("booking_id"),
            rs.getString("booking_code"),
            rs.getLong("user_id"),
            rs.getString("customer_username"),
            rs.getString("customer_name"),
            rs.getString("customer_email"),
            rs.getString("customer_phone"),
            rs.getLong("room_id"),
            rs.getString("room_number"),
            rs.getString("room_category"),
            rs.getInt("room_floor"),
            rs.getLong("price_per_night"),
            rs.getString("check_in"),
            rs.getString("check_out"),
            rs.getInt("nights"),
            rs.getLong("amount"),
            BookingStatus.valueOf(rs.getString("status")),
            rs.getString("created_at"),
            rs.getString("cancelled_at"),
            PaymentMethod.valueOf(rs.getString("payment_method")),
            rs.getString("masked_reference"),
            PaymentStatus.valueOf(rs.getString("payment_status")),
            rs.getString("paid_at")
        );
    }
}