package com.codealpha.hotel.service;

import com.codealpha.hotel.config.ConnectionProvider;
import com.codealpha.hotel.dao.AuditLogDao;
import com.codealpha.hotel.model.AuditEntry;
import com.codealpha.hotel.model.User;
import com.codealpha.hotel.util.DateUtil;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

public class AuditService {

    private final ConnectionProvider provider;
    private final AuditLogDao auditLogDao;

    public AuditService(ConnectionProvider provider, AuditLogDao auditLogDao) {
        this.provider = provider;
        this.auditLogDao = auditLogDao;
    }

    public void log(Connection conn, User actor, String action, String entity, Long entityId, String details)
        throws SQLException {
        Long actorId = actor != null ? actor.id() : null;
        String actorName = actor != null ? actor.username() : "SYSTEM";
        auditLogDao.insert(conn, new AuditEntry(
            0L,
            actorId,
            actorName,
            action,
            entity,
            entityId,
            details,
            DateUtil.nowIso()
        ));
    }

    public List<AuditEntry> searchLogs(
        User actor,
        String actionFilter,
        String entityFilter,
        String query,
        int limit
    ) {
        requireAdmin(actor);
        try {
            return provider.inReadOnly(conn -> auditLogDao.search(conn, actionFilter, entityFilter, query, limit));
        } catch (SQLException e) {
            throw new ServiceException("Failed to load audit log", e);
        }
    }

    static void requireAdmin(User actor) {
        if (actor == null || !actor.active() || !actor.isAdmin()) {
            throw new AuthorizationException("Administrator privileges are required for this action");
        }
    }

    static void requireAuthenticated(User actor) {
        if (actor == null || !actor.active()) {
            throw new AuthorizationException("Active authenticated session required");
        }
    }
}