package com.codealpha.hotel.dao;

import com.codealpha.hotel.model.Room;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public interface RoomDao {
    long insert(Connection conn, Room room) throws SQLException;
    void update(Connection conn, Room room) throws SQLException;
    void setActive(Connection conn, long roomId, boolean active) throws SQLException;
    void delete(Connection conn, long roomId) throws SQLException;
    Optional<Room> findById(Connection conn, long id) throws SQLException;
    Optional<Room> findByNumber(Connection conn, String number) throws SQLException;
    List<Room> findAll(Connection conn, boolean includeInactive) throws SQLException;
    List<Room> findAvailableRooms(Connection conn, String checkIn, String checkOut, String category, Integer minCapacity) throws SQLException;
    List<String> findDistinctCategories(Connection conn) throws SQLException;
    int countActiveRooms(Connection conn) throws SQLException;
}