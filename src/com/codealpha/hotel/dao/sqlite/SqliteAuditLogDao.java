package com.codealpha.hotel.dao.sqlite;

import com.codealpha.hotel.dao.AuditLogDao;
import com.codealpha.hotel.model.AuditEntry;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

public class SqliteAuditLogDao implements AuditLogDao {

    @Override
    public long insert(Connection conn, AuditEntry entry) throws SQLException {
        String sql = """
            INSERT INTO audit_log (actor_id, action, entity, entity_id, details, created_at)
            VALUES (?, ?, ?, ?, ?, ?)
            """;
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            if (entry.actorId() != null) {
                ps.setLong(1, entry.actorId());
            } else {
                ps.setNull(1, Types.INTEGER);
            }
            ps.setString(2, entry.action());
            ps.setString(3, entry.entity());
            if (entry.entityId() != null) {
                ps.setLong(4, entry.entityId());
            } else {
                ps.setNull(4, Types.INTEGER);
            }
            ps.setString(5, entry.details() == null ? "" : entry.details());
            ps.setString(6, entry.createdAt());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getLong(1);
                }
                throw new SQLException("Failed to retrieve generated audit_log id");
            }
        }
    }

    @Override
    public List<AuditEntry> search(
        Connection conn,
        String actionFilter,
        String entityFilter,
        String query,
        int limit
    ) throws SQLException {
        StringBuilder sql = new StringBuilder("""
            SELECT a.id,
                   a.actor_id,
                   COALESCE(u.username, 'SYSTEM') AS actor_username,
                   a.action,
                   a.entity,
                   a.entity_id,
                   a.details,
                   a.created_at
              FROM audit_log a
              LEFT JOIN users u ON u.id = a.actor_id
             WHERE 1=1
            """);
        List<Object> params = new ArrayList<>();

        if (actionFilter != null && !actionFilter.isBlank() && !"ALL".equalsIgnoreCase(actionFilter)) {
            sql.append(" AND a.action = ?");
            params.add(actionFilter.trim());
        }
        if (entityFilter != null && !entityFilter.isBlank() && !"ALL".equalsIgnoreCase(entityFilter)) {
            sql.append(" AND a.entity = ?");
            params.add(entityFilter.trim());
        }
        if (query != null && !query.isBlank()) {
            sql.append(" AND (LOWER(a.details) LIKE ? OR LOWER(a.action) LIKE ? OR LOWER(COALESCE(u.username, 'SYSTEM')) LIKE ?)");
            String pattern = "%" + query.trim().toLowerCase() + "%";
            params.add(pattern);
            params.add(pattern);
            params.add(pattern);
        }
        sql.append(" ORDER BY a.id DESC LIMIT ?");
        params.add(Math.max(1, limit));

        try (PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            List<AuditEntry> list = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    long actorVal = rs.getLong("actor_id");
                    Long actorId = rs.wasNull() ? null : actorVal;
                    long entityVal = rs.getLong("entity_id");
                    Long entityId = rs.wasNull() ? null : entityVal;
                    list.add(new AuditEntry(
                        rs.getLong("id"),
                        actorId,
                        rs.getString("actor_username"),
                        rs.getString("action"),
                        rs.getString("entity"),
                        entityId,
                        rs.getString("details"),
                        rs.getString("created_at")
                    ));
                }
            }
            return list;
        }
    }
}