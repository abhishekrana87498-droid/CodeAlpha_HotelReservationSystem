package com.codealpha.hotel.dao.sqlite;

import com.codealpha.hotel.dao.PaymentDao;
import com.codealpha.hotel.model.Payment;
import com.codealpha.hotel.model.PaymentMethod;
import com.codealpha.hotel.model.PaymentStatus;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Optional;

public class SqlitePaymentDao implements PaymentDao {

    @Override
    public long insert(Connection conn, Payment payment) throws SQLException {
        String sql = """
            INSERT INTO payments (booking_id, method, masked_reference, amount, status, paid_at)
            VALUES (?, ?, ?, ?, ?, ?)
            """;
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, payment.bookingId());
            ps.setString(2, payment.method().name());
            ps.setString(3, payment.maskedReference());
            ps.setLong(4, payment.amount());
            ps.setString(5, payment.status().name());
            ps.setString(6, payment.paidAt());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getLong(1);
                }
                throw new SQLException("Failed to retrieve generated payment id");
            }
        }
    }

    @Override
    public Optional<Payment> findByBookingId(Connection conn, long bookingId) throws SQLException {
        String sql = "SELECT * FROM payments WHERE booking_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, bookingId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                return Optional.of(new Payment(
                    rs.getLong("id"),
                    rs.getLong("booking_id"),
                    PaymentMethod.valueOf(rs.getString("method")),
                    rs.getString("masked_reference"),
                    rs.getLong("amount"),
                    PaymentStatus.valueOf(rs.getString("status")),
                    rs.getString("paid_at")
                ));
            }
        }
    }

    @Override
    public void updateStatus(Connection conn, long bookingId, PaymentStatus status, String paidAt) throws SQLException {
        String sql = "UPDATE payments SET status = ?, paid_at = COALESCE(?, paid_at) WHERE booking_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setString(2, paidAt);
            ps.setLong(3, bookingId);
            ps.executeUpdate();
        }
    }
}