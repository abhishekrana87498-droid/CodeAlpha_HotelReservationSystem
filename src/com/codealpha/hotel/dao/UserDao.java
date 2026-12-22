package com.codealpha.hotel.dao;

import com.codealpha.hotel.model.Role;
import com.codealpha.hotel.model.User;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public interface UserDao {
    long insert(Connection conn, User user) throws SQLException;
    Optional<User> findById(Connection conn, long id) throws SQLException;
    Optional<User> findByUsername(Connection conn, String username) throws SQLException;
    List<User> findCustomers(Connection conn, String searchQuery) throws SQLException;
    int countByRole(Connection conn, Role role) throws SQLException;
    void updateProfile(Connection conn, long userId, String fullName, String email, String phone) throws SQLException;
    void updatePassword(Connection conn, long userId, String passwordHash, String salt, boolean mustChangePassword) throws SQLException;
    void updateLoginFailure(Connection conn, long userId, int failedAttempts, String lockedUntil) throws SQLException;
    void resetLoginFailure(Connection conn, long userId) throws SQLException;
    void setActive(Connection conn, long userId, boolean active) throws SQLException;
}