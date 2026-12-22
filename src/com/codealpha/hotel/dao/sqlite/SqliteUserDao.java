package com.codealpha.hotel.dao.sqlite;

import com.codealpha.hotel.dao.UserDao;
import com.codealpha.hotel.model.Role;
import com.codealpha.hotel.model.User;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class SqliteUserDao implements UserDao {

    @Override
    public long insert(Connection conn, User user) throws SQLException {
        String sql = """
            INSERT INTO users (
                username, full_name, email, phone, role, password_hash, salt,
                active, must_change_password, failed_attempts, locked_until, created_at
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, user.username());
            ps.setString(2, user.fullName());
            ps.setString(3, user.email());
            ps.setString(4, user.phone());
            ps.setString(5, user.role().name());
            ps.setString(6, user.passwordHash());
            ps.setString(7, user.salt());
            ps.setInt(8, user.active() ? 1 : 0);
            ps.setInt(9, user.mustChangePassword() ? 1 : 0);
            ps.setInt(10, user.failedAttempts());
            ps.setString(11, user.lockedUntil());
            ps.setString(12, user.createdAt());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getLong(1);
                }
                throw new SQLException("Failed to retrieve generated user id");
            }
        }
    }

    @Override
    public Optional<User> findById(Connection conn, long id) throws SQLException {
        String sql = "SELECT * FROM users WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public Optional<User> findByUsername(Connection conn, String username) throws SQLException {
        String sql = "SELECT * FROM users WHERE username = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public List<User> findCustomers(Connection conn, String searchQuery) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT * FROM users WHERE role = 'CUSTOMER'");
        List<Object> params = new ArrayList<>();
        if (searchQuery != null && !searchQuery.isBlank()) {
            sql.append(" AND (LOWER(username) LIKE ? OR LOWER(full_name) LIKE ? OR LOWER(email) LIKE ? OR phone LIKE ?)");
            String pattern = "%" + searchQuery.trim().toLowerCase() + "%";
            params.add(pattern);
            params.add(pattern);
            params.add(pattern);
            params.add(pattern);
        }
        sql.append(" ORDER BY created_at DESC");

        try (PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            List<User> list = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            return list;
        }
    }

    @Override
    public int countByRole(Connection conn, Role role) throws SQLException {
        String sql = "SELECT COUNT(*) FROM users WHERE role = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, role.name());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    @Override
    public void updateProfile(Connection conn, long userId, String fullName, String email, String phone) throws SQLException {
        String sql = "UPDATE users SET full_name = ?, email = ?, phone = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, fullName);
            ps.setString(2, email);
            ps.setString(3, phone);
            ps.setLong(4, userId);
            ps.executeUpdate();
        }
    }

    @Override
    public void updatePassword(Connection conn, long userId, String passwordHash, String salt, boolean mustChangePassword)
        throws SQLException {
        String sql = "UPDATE users SET password_hash = ?, salt = ?, must_change_password = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, passwordHash);
            ps.setString(2, salt);
            ps.setInt(3, mustChangePassword ? 1 : 0);
            ps.setLong(4, userId);
            ps.executeUpdate();
        }
    }

    @Override
    public void updateLoginFailure(Connection conn, long userId, int failedAttempts, String lockedUntil) throws SQLException {
        String sql = "UPDATE users SET failed_attempts = ?, locked_until = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, failedAttempts);
            ps.setString(2, lockedUntil);
            ps.setLong(3, userId);
            ps.executeUpdate();
        }
    }

    @Override
    public void resetLoginFailure(Connection conn, long userId) throws SQLException {
        String sql = "UPDATE users SET failed_attempts = 0, locked_until = NULL WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            ps.executeUpdate();
        }
    }

    @Override
    public void setActive(Connection conn, long userId, boolean active) throws SQLException {
        String sql = "UPDATE users SET active = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, active ? 1 : 0);
            ps.setLong(2, userId);
            ps.executeUpdate();
        }
    }

    private static User mapRow(ResultSet rs) throws SQLException {
        return new User(
            rs.getLong("id"),
            rs.getString("username"),
            rs.getString("full_name"),
            rs.getString("email"),
            rs.getString("phone"),
            Role.valueOf(rs.getString("role")),
            rs.getString("password_hash"),
            rs.getString("salt"),
            rs.getInt("active") == 1,
            rs.getInt("must_change_password") == 1,
            rs.getInt("failed_attempts"),
            rs.getString("locked_until"),
            rs.getString("created_at")
        );
    }
}