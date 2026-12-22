package com.codealpha.hotel.dao;

import com.codealpha.hotel.model.AuditEntry;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

public interface AuditLogDao {
    long insert(Connection conn, AuditEntry entry) throws SQLException;
    List<AuditEntry> search(Connection conn, String actionFilter, String entityFilter, String query, int limit) throws SQLException;
}