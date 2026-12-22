package com.codealpha.hotel.dao.sqlite;

import com.codealpha.hotel.dao.RoomDao;
import com.codealpha.hotel.model.Room;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class SqliteRoomDao implements RoomDao {

    @Override
    public long insert(Connection conn, Room room) throws SQLException {
        String sql = """
            INSERT INTO rooms (number, category, price_per_night, capacity, floor, description, active)
            VALUES (?, ?, ?, ?, ?, ?, ?)
            """;
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, room.number());
            ps.setString(2, room.category());
            ps.setLong(3, room.pricePerNight());
            ps.setInt(4, room.capacity());
            ps.setInt(5, room.floor());
            ps.setString(6, room.description());
            ps.setInt(7, room.active() ? 1 : 0);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getLong(1);
                }
                throw new SQLException("Failed to retrieve generated room id");
            }
        }
    }

    @Override
    public void update(Connection conn, Room room) throws SQLException {
        String sql = """
            UPDATE rooms
               SET number = ?, category = ?, price_per_night = ?, capacity = ?,
                   floor = ?, description = ?, active = ?
             WHERE id = ?
            """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, room.number());
            ps.setString(2, room.category());
            ps.setLong(3, room.pricePerNight());
            ps.setInt(4, room.capacity());
            ps.setInt(5, room.floor());
            ps.setString(6, room.description());
            ps.setInt(7, room.active() ? 1 : 0);
            ps.setLong(8, room.id());
            ps.executeUpdate();
        }
    }

    @Override
    public void setActive(Connection conn, long roomId, boolean active) throws SQLException {
        String sql = "UPDATE rooms SET active = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, active ? 1 : 0);
            ps.setLong(2, roomId);
            ps.executeUpdate();
        }
    }

    @Override
    public void delete(Connection conn, long roomId) throws SQLException {
        String sql = "DELETE FROM rooms WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, roomId);
            ps.executeUpdate();
        }
    }

    @Override
    public Optional<Room> findById(Connection conn, long id) throws SQLException {
        String sql = "SELECT * FROM rooms WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public Optional<Room> findByNumber(Connection conn, String number) throws SQLException {
        String sql = "SELECT * FROM rooms WHERE number = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, number);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public List<Room> findAll(Connection conn, boolean includeInactive) throws SQLException {
        String sql = includeInactive
            ? "SELECT * FROM rooms ORDER BY floor ASC, number ASC"
            : "SELECT * FROM rooms WHERE active = 1 ORDER BY floor ASC, number ASC";
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<Room> rooms = new ArrayList<>();
            while (rs.next()) {
                rooms.add(mapRow(rs));
            }
            return rooms;
        }
    }

    @Override
    public List<Room> findAvailableRooms(
        Connection conn,
        String checkIn,
        String checkOut,
        String category,
        Integer minCapacity
    ) throws SQLException {
        StringBuilder sql = new StringBuilder("""
            SELECT r.*
              FROM rooms r
             WHERE r.active = 1
               AND NOT EXISTS (
                   SELECT 1
                     FROM bookings b
                    WHERE b.room_id = r.id
                      AND b.status IN ('CONFIRMED', 'CHECKED_IN')
                      AND b.check_in < ?
                      AND b.check_out > ?
               )
            """);
        List<Object> params = new ArrayList<>();
        params.add(checkOut);
        params.add(checkIn);

        if (category != null && !category.isBlank() && !"ALL".equalsIgnoreCase(category)) {
            sql.append(" AND UPPER(r.category) = UPPER(?)");
            params.add(category.trim());
        }
        if (minCapacity != null && minCapacity > 0) {
            sql.append(" AND r.capacity >= ?");
            params.add(minCapacity);
        }
        sql.append(" ORDER BY r.price_per_night ASC, r.number ASC");

        try (PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            List<Room> list = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            return list;
        }
    }

    @Override
    public List<String> findDistinctCategories(Connection conn) throws SQLException {
        String sql = "SELECT DISTINCT category FROM rooms WHERE active = 1 ORDER BY category ASC";
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<String> categories = new ArrayList<>();
            while (rs.next()) {
                categories.add(rs.getString(1));
            }
            return categories;
        }
    }

    @Override
    public int countActiveRooms(Connection conn) throws SQLException {
        String sql = "SELECT COUNT(*) FROM rooms WHERE active = 1";
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    private static Room mapRow(ResultSet rs) throws SQLException {
        return new Room(
            rs.getLong("id"),
            rs.getString("number"),
            rs.getString("category"),
            rs.getLong("price_per_night"),
            rs.getInt("capacity"),
            rs.getInt("floor"),
            rs.getString("description"),
            rs.getInt("active") == 1
        );
    }
}