package com.legalcasex.audit.dto;

import com.legalcasex.audit.entity.AuditLog;
import com.legalcasex.audit.entity.LoginHistory;

import java.time.Instant;

public final class AuditDtos {

    private AuditDtos() {
    }

    public record AuditLogResponse(Long id, Long userId, String userEmail, String action,
                                   String entityType, String entityId, String details,
                                   String ipAddress, Instant occurredAt) {
        public static AuditLogResponse from(AuditLog log) {
            return new AuditLogResponse(log.getId(), log.getUserId(), log.getUserEmail(), log.getAction(),
                    log.getEntityType(), log.getEntityId(), log.getDetails(), log.getIpAddress(),
                    log.getOccurredAt());
        }
    }

    public record LoginHistoryResponse(Long id, String email, boolean success, String ipAddress,
                                       String userAgent, String reason, Instant occurredAt) {
        public static LoginHistoryResponse from(LoginHistory history) {
            return new LoginHistoryResponse(history.getId(), history.getEmail(), history.isSuccess(),
                    history.getIpAddress(), history.getUserAgent(), history.getReason(),
                    history.getOccurredAt());
        }
    }
}
