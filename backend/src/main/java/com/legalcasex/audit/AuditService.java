package com.legalcasex.audit;

import com.legalcasex.audit.entity.AuditLog;
import com.legalcasex.audit.entity.LoginHistory;
import com.legalcasex.audit.repository.AuditLogRepository;
import com.legalcasex.audit.repository.LoginHistoryRepository;
import com.legalcasex.security.AppUserPrincipal;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class AuditService {

    private final AuditLogRepository auditLogRepository;
    private final LoginHistoryRepository loginHistoryRepository;

    public AuditService(AuditLogRepository auditLogRepository, LoginHistoryRepository loginHistoryRepository) {
        this.auditLogRepository = auditLogRepository;
        this.loginHistoryRepository = loginHistoryRepository;
    }

    @Transactional
    public void record(String action, String entityType, Object entityId, String details) {
        AuditLog log = new AuditLog();
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof AppUserPrincipal principal) {
            log.setUserId(principal.getId());
            log.setUserEmail(principal.getEmail());
        }
        log.setAction(action);
        log.setEntityType(entityType);
        log.setEntityId(entityId == null ? null : String.valueOf(entityId));
        log.setDetails(details);
        log.setOccurredAt(Instant.now());
        auditLogRepository.save(log);
    }

    @Transactional
    public void recordLogin(String email, boolean success, String ipAddress, String userAgent, String reason) {
        LoginHistory history = new LoginHistory();
        history.setEmail(email);
        history.setSuccess(success);
        history.setIpAddress(ipAddress);
        history.setUserAgent(userAgent);
        history.setReason(reason);
        history.setOccurredAt(Instant.now());
        loginHistoryRepository.save(history);
    }
}
