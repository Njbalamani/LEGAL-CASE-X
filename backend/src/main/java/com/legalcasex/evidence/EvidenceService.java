package com.legalcasex.evidence;

import com.legalcasex.audit.AuditService;
import com.legalcasex.cases.CaseService;
import com.legalcasex.cases.entity.LegalCase;
import com.legalcasex.common.ApiException;
import com.legalcasex.common.PageResponse;
import com.legalcasex.common.enums.Enums.EvidenceCategory;
import com.legalcasex.common.enums.Enums.EvidenceStatus;
import com.legalcasex.documents.StorageService;
import com.legalcasex.documents.StorageService.StoredFile;
import com.legalcasex.evidence.dto.EvidenceDtos.CustodyRequest;
import com.legalcasex.evidence.dto.EvidenceDtos.CustodyResponse;
import com.legalcasex.evidence.dto.EvidenceDtos.EvidenceDownload;
import com.legalcasex.evidence.dto.EvidenceDtos.EvidenceResponse;
import com.legalcasex.evidence.dto.EvidenceDtos.EvidenceStatusRequest;
import com.legalcasex.evidence.entity.Evidence;
import com.legalcasex.evidence.entity.EvidenceCustodyLog;
import com.legalcasex.evidence.repository.EvidenceCustodyLogRepository;
import com.legalcasex.evidence.repository.EvidenceRepository;
import com.legalcasex.security.SecurityUtils;
import com.legalcasex.users.entity.User;
import com.legalcasex.users.repository.UserRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.time.LocalDate;
import java.time.Year;
import java.util.List;

@Service
public class EvidenceService {

    private final EvidenceRepository evidenceRepository;
    private final EvidenceCustodyLogRepository custodyRepository;
    private final StorageService storageService;
    private final CaseService caseService;
    private final UserRepository userRepository;
    private final AuditService auditService;

    public EvidenceService(EvidenceRepository evidenceRepository,
                           EvidenceCustodyLogRepository custodyRepository,
                           StorageService storageService,
                           CaseService caseService,
                           UserRepository userRepository,
                           AuditService auditService) {
        this.evidenceRepository = evidenceRepository;
        this.custodyRepository = custodyRepository;
        this.storageService = storageService;
        this.caseService = caseService;
        this.userRepository = userRepository;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public PageResponse<EvidenceResponse> list(String keyword, EvidenceCategory category,
                                               EvidenceStatus status, Long caseId, int page, int size) {
        requireStaff();
        var pageable = PageRequest.of(page, Math.min(Math.max(size, 1), 100),
                Sort.by(Sort.Direction.DESC, "createdAt"));
        return PageResponse.from(evidenceRepository.search(blankToNull(keyword), category, status,
                caseId, pageable), EvidenceResponse::from);
    }

    @Transactional
    public EvidenceResponse register(Long caseId, EvidenceCategory category, String title,
                                     String description, LocalDate collectedDate, String location,
                                     String notes, MultipartFile file) {
        requireStaff();
        LegalCase legalCase = caseService.requireAccessible(caseId);
        User registrar = currentUser();
        Evidence evidence = new Evidence();
        evidence.setEvidenceCode(nextCode());
        evidence.setLegalCase(legalCase);
        evidence.setCategory(category == null ? EvidenceCategory.OTHER : category);
        evidence.setStatus(EvidenceStatus.COLLECTED);
        evidence.setTitle(title);
        evidence.setDescription(description);
        evidence.setCollectedDate(collectedDate == null ? LocalDate.now() : collectedDate);
        evidence.setLocation(location);
        evidence.setNotes(notes);
        evidence.setRegisteredBy(registrar);
        if (file != null && !file.isEmpty()) {
            StoredFile stored = storageService.store(file, "evidence");
            evidence.setFileName(stored.fileName());
            evidence.setOriginalName(stored.originalName());
            evidence.setContentType(stored.contentType());
            evidence.setSizeBytes(stored.sizeBytes());
            evidence.setStoragePath(stored.relativePath());
            evidence.setChecksum(stored.checksum());
        }
        evidenceRepository.save(evidence);
        logCustody(evidence, registrar, "REGISTERED", "Evidence registered", null);
        if (file != null && !file.isEmpty()) {
            logCustody(evidence, registrar, "FILE_ATTACHED", file.getOriginalFilename(), null);
        }
        caseService.addTimeline(legalCase, "EVIDENCE_REGISTERED", "Evidence registered: " + evidence.getEvidenceCode());
        auditService.record("EVIDENCE_REGISTERED", "Evidence", evidence.getId(),
                "Registered evidence " + evidence.getEvidenceCode());
        return EvidenceResponse.from(evidence);
    }

    @Transactional
    public EvidenceResponse get(Long id, String ipAddress) {
        requireStaff();
        Evidence evidence = require(id);
        logCustody(evidence, currentUser(), "ACCESSED", "Evidence record viewed", ipAddress);
        auditService.record("EVIDENCE_VIEWED", "Evidence", evidence.getId(),
                "Viewed evidence " + evidence.getEvidenceCode());
        return EvidenceResponse.from(evidence);
    }

    @Transactional
    public EvidenceDownload download(Long id, String ipAddress) {
        requireStaff();
        Evidence evidence = require(id);
        if (evidence.getStoragePath() == null) {
            throw ApiException.notFound("No file is attached to this evidence record");
        }
        logCustody(evidence, currentUser(), "FILE_ACCESSED", "Evidence file downloaded", ipAddress);
        auditService.record("EVIDENCE_FILE_DOWNLOADED", "Evidence", evidence.getId(),
                "Downloaded evidence file " + evidence.getOriginalName());
        return new EvidenceDownload(storageService.load(evidence.getStoragePath()),
                evidence.getContentType(), evidence.getOriginalName());
    }

    @Transactional
    public EvidenceResponse submit(Long id, EvidenceStatusRequest request) {
        requireStaff();
        Evidence evidence = require(id);
        evidence.setStatus(EvidenceStatus.SUBMITTED);
        evidence.setSubmittedDate(LocalDate.now());
        evidence.setSubmittedBy(currentUser());
        if (request != null && request.notes() != null) {
            evidence.setNotes(request.notes());
        }
        evidenceRepository.save(evidence);
        logCustody(evidence, currentUser(), "SUBMITTED", "Evidence submitted to court file", null);
        caseService.addTimeline(evidence.getLegalCase(), "EVIDENCE_SUBMITTED",
                "Evidence submitted: " + evidence.getEvidenceCode());
        auditService.record("EVIDENCE_SUBMITTED", "Evidence", evidence.getId(),
                "Submitted evidence " + evidence.getEvidenceCode());
        return EvidenceResponse.from(evidence);
    }

    @Transactional
    public EvidenceResponse updateStatus(Long id, EvidenceStatusRequest request) {
        requireStaff();
        Evidence evidence = require(id);
        evidence.setStatus(request.status());
        if (request.notes() != null) {
            evidence.setNotes(request.notes());
        }
        if (request.status() == EvidenceStatus.SUBMITTED && evidence.getSubmittedDate() == null) {
            evidence.setSubmittedDate(LocalDate.now());
            evidence.setSubmittedBy(currentUser());
        }
        evidenceRepository.save(evidence);
        logCustody(evidence, currentUser(), "STATUS_CHANGED", "Status changed to " + request.status(), null);
        auditService.record("EVIDENCE_STATUS_CHANGED", "Evidence", evidence.getId(),
                "Status " + request.status());
        return EvidenceResponse.from(evidence);
    }

    @Transactional
    public CustodyResponse addCustody(Long id, CustodyRequest request, String ipAddress) {
        requireStaff();
        Evidence evidence = require(id);
        EvidenceCustodyLog log = logCustody(evidence, currentUser(), request.action(), request.notes(), ipAddress);
        auditService.record("EVIDENCE_CUSTODY_UPDATED", "Evidence", evidence.getId(),
                request.action());
        return CustodyResponse.from(log);
    }

    @Transactional(readOnly = true)
    public PageResponse<CustodyResponse> custody(Long id, int page, int size) {
        requireStaff();
        require(id);
        var result = custodyRepository.findByEvidenceIdOrderByOccurredAtDesc(id,
                PageRequest.of(page, Math.min(size, 100)));
        return PageResponse.from(result, CustodyResponse::from);
    }

    private Evidence require(Long id) {
        return evidenceRepository.findById(id).orElseThrow(() -> ApiException.notFound("Evidence not found"));
    }

    private EvidenceCustodyLog logCustody(Evidence evidence, User actor, String action, String notes,
                                          String ipAddress) {
        EvidenceCustodyLog log = new EvidenceCustodyLog();
        log.setEvidence(evidence);
        log.setActor(actor);
        log.setAction(action);
        log.setNotes(notes);
        log.setIpAddress(ipAddress);
        log.setOccurredAt(Instant.now());
        return custodyRepository.save(log);
    }

    private String nextCode() {
        int year = Year.now().getValue();
        long next = evidenceRepository.count() + 1001;
        String code = "EVD-" + year + "-" + String.format("%05d", next);
        while (evidenceRepository.findByEvidenceCode(code).isPresent()) {
            next++;
            code = "EVD-" + year + "-" + String.format("%05d", next);
        }
        return code;
    }

    private User currentUser() {
        return userRepository.findById(SecurityUtils.currentUserId())
                .orElseThrow(() -> ApiException.notFound("Current user not found"));
    }

    private void requireStaff() {
        if (SecurityUtils.isClient()) {
            throw ApiException.forbidden("Evidence records are restricted to firm staff");
        }
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
