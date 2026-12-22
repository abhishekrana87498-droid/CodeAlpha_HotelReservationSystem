package com.codealpha.hotel.dao;

import com.codealpha.hotel.model.Payment;
import com.codealpha.hotel.model.PaymentStatus;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Optional;

public interface PaymentDao {
    long insert(Connection conn, Payment payment) throws SQLException;
    Optional<Payment> findByBookingId(Connection conn, long bookingId) throws SQLException;
    void updateStatus(Connection conn, long bookingId, PaymentStatus status, String paidAt) throws SQLException;
}