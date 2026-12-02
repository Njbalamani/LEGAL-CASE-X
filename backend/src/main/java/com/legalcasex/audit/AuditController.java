package com.legalcasex.audit;

import com.legalcasex.audit.dto.AuditDtos.AuditLogResponse;
import com.legalcasex.audit.dto.AuditDtos.LoginHistoryResponse;
import com.legalcasex.audit.repository.AuditLogRepository;
import com.legalcasex.audit.repository.LoginHistoryRepository;
import com.legalcasex.common.PageResponse;
import com.legalcasex.security.SecurityUtils;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/audit")
public class AuditController {

    private final AuditLogRepository auditLogRepository;
    private final LoginHistoryRepository loginHistoryRepository;

    public AuditController(AuditLogRepository auditLogRepository,
                           LoginHistoryRepository loginHistoryRepository) {
        this.auditLogRepository = auditLogRepository;
        this.loginHistoryRepository = loginHistoryRepository;
    }

    @GetMapping("/logs")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FIRM_ADMIN')")
    public PageResponse<AuditLogResponse> logs(@RequestParam(required = false) String keyword,
                                               @RequestParam(required = false) String action,
                                               @RequestParam(defaultValue = "0") int page,
                                               @RequestParam(defaultValue = "20") int size) {
        var result = auditLogRepository.search(blankToNull(keyword), blankToNull(action),
                PageRequest.of(page, Math.min(size, 100), Sort.by(Sort.Direction.DESC, "occurredAt")));
        return PageResponse.from(result, AuditLogResponse::from);
    }

    @GetMapping("/login-history")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FIRM_ADMIN')")
    public PageResponse<LoginHistoryResponse> loginHistory(@RequestParam(required = false) String email,
                                                           @RequestParam(defaultValue = "0") int page,
                                                           @RequestParam(defaultValue = "20") int size) {
        var pageable = PageRequest.of(page, Math.min(size, 100));
        var result = (email == null || email.isBlank())
                ? loginHistoryRepository.findAllByOrderByOccurredAtDesc(pageable)
                : loginHistoryRepository.findByEmailIgnoreCaseOrderByOccurredAtDesc(email, pageable);
        return PageResponse.from(result, LoginHistoryResponse::from);
    }

    @GetMapping("/my-activity")
    public PageResponse<AuditLogResponse> myActivity(@RequestParam(defaultValue = "0") int page,
                                                     @RequestParam(defaultValue = "20") int size) {
        var result = auditLogRepository.findByUserIdOrderByOccurredAtDesc(SecurityUtils.currentUserId(),
                PageRequest.of(page, Math.min(size, 100)));
        return PageResponse.from(result, AuditLogResponse::from);
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
