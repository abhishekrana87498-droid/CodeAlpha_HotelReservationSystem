package com.codealpha.hotel.model;

public record AuditEntry(
    long id,
    Long actorId,
    String actorUsername,
    String action,
    String entity,
    Long entityId,
    String details,
    String createdAt
) {
}