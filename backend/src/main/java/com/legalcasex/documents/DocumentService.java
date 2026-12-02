package com.legalcasex.documents;

import com.legalcasex.audit.AuditService;
import com.legalcasex.cases.CaseService;
import com.legalcasex.cases.entity.LegalCase;
import com.legalcasex.clients.entity.Client;
import com.legalcasex.clients.repository.ClientRepository;
import com.legalcasex.common.ApiException;
import com.legalcasex.common.PageResponse;
import com.legalcasex.common.enums.Enums.DocumentAccessLevel;
import com.legalcasex.common.enums.Enums.DocumentCategory;
import com.legalcasex.common.enums.Enums.Role;
import com.legalcasex.documents.StorageService.StoredFile;
import com.legalcasex.documents.dto.DocumentDtos.AccessLogResponse;
import com.legalcasex.documents.dto.DocumentDtos.DocumentDownload;
import com.legalcasex.documents.dto.DocumentDtos.DocumentResponse;
import com.legalcasex.documents.dto.DocumentDtos.VersionResponse;
import com.legalcasex.documents.entity.DocumentAccessLog;
import com.legalcasex.documents.entity.DocumentVersion;
import com.legalcasex.documents.entity.LegalDocument;
import com.legalcasex.documents.repository.DocumentAccessLogRepository;
import com.legalcasex.documents.repository.DocumentRepository;
import com.legalcasex.documents.repository.DocumentVersionRepository;
import com.legalcasex.security.SecurityUtils;
import com.legalcasex.users.entity.User;
import com.legalcasex.users.repository.UserRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

@Service
public class DocumentService {

    private final DocumentRepository documentRepository;
    private final DocumentVersionRepository versionRepository;
    private final DocumentAccessLogRepository accessLogRepository;
    private final StorageService storageService;
    private final CaseService caseService;
    private final ClientRepository clientRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;

    public DocumentService(DocumentRepository documentRepository,
                           DocumentVersionRepository versionRepository,
                           DocumentAccessLogRepository accessLogRepository,
                           StorageService storageService,
                           CaseService caseService,
                           ClientRepository clientRepository,
                           UserRepository userRepository,
                           AuditService auditService) {
        this.documentRepository = documentRepository;
        this.versionRepository = versionRepository;
        this.accessLogRepository = accessLogRepository;
        this.storageService = storageService;
        this.caseService = caseService;
        this.clientRepository = clientRepository;
        this.userRepository = userRepository;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public PageResponse<DocumentResponse> list(String keyword, DocumentCategory category, Long caseId,
                                               Long clientId, int page, int size) {
        boolean clientScope = SecurityUtils.isClient();
        Long effectiveClientId = clientId;
        if (clientScope) {
            effectiveClientId = currentClient().getId();
        }
        var pageable = PageRequest.of(page, Math.min(Math.max(size, 1), 100),
                Sort.by(Sort.Direction.DESC, "createdAt"));
        var result = documentRepository.search(blankToNull(keyword), category, caseId, effectiveClientId,
                clientScope, DocumentAccessLevel.PRIVATE, pageable);
        return PageResponse.from(result, DocumentResponse::from);
    }

    @Transactional
    public DocumentResponse upload(Long caseId, Long clientId, DocumentCategory category,
                                   DocumentAccessLevel accessLevel, String description, MultipartFile file) {
        requireStaff();
        LegalCase legalCase = caseId == null ? null : caseService.requireAccessible(caseId);
        Client client = resolveClient(clientId, legalCase);
        if (legalCase == null && client == null) {
            throw ApiException.badRequest("A case or client must be selected for a document");
        }
        StoredFile stored = storageService.store(file, "documents");
        User uploader = currentUser();
        LegalDocument document = new LegalDocument();
        document.setLegalCase(legalCase);
        document.setClient(client);
        document.setCategory(category == null ? DocumentCategory.OTHER : category);
        document.setAccessLevel(accessLevel == null ? DocumentAccessLevel.CASE_TEAM : accessLevel);
        document.setFileName(stored.fileName());
        document.setOriginalName(stored.originalName());
        document.setContentType(stored.contentType());
        document.setSizeBytes(stored.sizeBytes());
        document.setStoragePath(stored.relativePath());
        document.setChecksum(stored.checksum());
        document.setDescription(description);
        document.setCurrentVersion(1);
        document.setUploadedBy(uploader);
        documentRepository.save(document);

        DocumentVersion version = new DocumentVersion();
        version.setDocument(document);
        version.setVersionNumber(1);
        version.setFileName(stored.fileName());
        version.setOriginalName(stored.originalName());
        version.setContentType(stored.contentType());
        version.setSizeBytes(stored.sizeBytes());
        version.setStoragePath(stored.relativePath());
        version.setChecksum(stored.checksum());
        version.setUploadedBy(uploader);
        versionRepository.save(version);

        logAccess(document, uploader, "UPLOAD", null);
        if (legalCase != null) {
            caseService.addTimeline(legalCase, "DOCUMENT_UPLOADED",
                    "Document uploaded: " + stored.originalName());
        }
        auditService.record("DOCUMENT_UPLOADED", "Document", document.getId(),
                "Uploaded " + stored.originalName());
        return DocumentResponse.from(document);
    }

    @Transactional
    public VersionResponse uploadVersion(Long documentId, String notes, MultipartFile file) {
        requireStaff();
        LegalDocument document = requireAccessible(documentId);
        requireManagePermission(document);
        StoredFile stored = storageService.store(file, "documents");
        int nextVersion = document.getCurrentVersion() + 1;
        DocumentVersion version = new DocumentVersion();
        version.setDocument(document);
        version.setVersionNumber(nextVersion);
        version.setFileName(stored.fileName());
        version.setOriginalName(stored.originalName());
        version.setContentType(stored.contentType());
        version.setSizeBytes(stored.sizeBytes());
        version.setStoragePath(stored.relativePath());
        version.setChecksum(stored.checksum());
        version.setNotes(notes);
        version.setUploadedBy(currentUser());
        versionRepository.save(version);

        document.setCurrentVersion(nextVersion);
        document.setFileName(stored.fileName());
        document.setOriginalName(stored.originalName());
        document.setContentType(stored.contentType());
        document.setSizeBytes(stored.sizeBytes());
        document.setStoragePath(stored.relativePath());
        document.setChecksum(stored.checksum());
        documentRepository.save(document);
        logAccess(document, currentUser(), "NEW_VERSION", null);
        auditService.record("DOCUMENT_VERSION_ADDED", "Document", document.getId(),
                "Version " + nextVersion + " for " + document.getOriginalName());
        return VersionResponse.from(version);
    }

    @Transactional(readOnly = true)
    public DocumentResponse get(Long id) {
        return DocumentResponse.from(requireAccessible(id));
    }

    @Transactional
    public DocumentDownload download(Long id, String ipAddress, boolean inline) {
        LegalDocument document = requireAccessible(id);
        var resource = storageService.load(document.getStoragePath());
        logAccess(document, currentUser(), inline ? "PREVIEW" : "DOWNLOAD", ipAddress);
        auditService.record(inline ? "DOCUMENT_PREVIEWED" : "DOCUMENT_DOWNLOADED", "Document",
                document.getId(), document.getOriginalName());
        return new DocumentDownload(resource, document.getContentType(), document.getOriginalName());
    }

    @Transactional(readOnly = true)
    public List<VersionResponse> versions(Long id) {
        requireAccessible(id);
        return versionRepository.findByDocumentIdOrderByVersionNumberDesc(id).stream()
                .map(VersionResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public PageResponse<AccessLogResponse> accessLog(Long id, int page, int size) {
        requireAccessible(id);
        if (SecurityUtils.isClient()) {
            throw ApiException.forbidden("Clients cannot view document access logs");
        }
        var result = accessLogRepository.findByDocumentIdOrderByOccurredAtDesc(id,
                PageRequest.of(page, Math.min(size, 100)));
        return PageResponse.from(result, AccessLogResponse::from);
    }

    @Transactional
    public void delete(Long id) {
        requireStaff();
        LegalDocument document = requireAccessible(id);
        requireManagePermission(document);
        document.setDeleted(true);
        documentRepository.save(document);
        auditService.record("DOCUMENT_DELETED", "Document", document.getId(),
                "Soft-deleted " + document.getOriginalName());
    }

    @Transactional(readOnly = true)
    public LegalDocument requireAccessible(Long id) {
        LegalDocument document = documentRepository.findById(id)
                .filter(d -> !d.isDeleted())
                .orElseThrow(() -> ApiException.notFound("Document not found"));
        if (SecurityUtils.isClient()) {
            Client own = currentClient();
            boolean ownsCase = document.getLegalCase() != null
                    && Objects.equals(document.getLegalCase().getClient().getId(), own.getId());
            boolean ownsClient = document.getClient() != null
                    && Objects.equals(document.getClient().getId(), own.getId());
            if ((!ownsCase && !ownsClient) || document.getAccessLevel() == DocumentAccessLevel.PRIVATE) {
                throw ApiException.forbidden("You do not have access to this document");
            }
        } else if (document.getAccessLevel() == DocumentAccessLevel.PRIVATE) {
            requirePrivatePermission(document);
        }
        return document;
    }

    private void requirePrivatePermission(LegalDocument document) {
        if (SecurityUtils.hasAnyRole(Role.SUPER_ADMIN, Role.FIRM_ADMIN)) {
            return;
        }
        boolean uploader = document.getUploadedBy() != null
                && Objects.equals(document.getUploadedBy().getId(), SecurityUtils.currentUserId());
        boolean lead = document.getLegalCase() != null && document.getLegalCase().getLeadLawyer() != null
                && Objects.equals(document.getLegalCase().getLeadLawyer().getId(),
                SecurityUtils.lawyerIdOrNull());
        if (!uploader && !lead) {
            throw ApiException.forbidden("This document is private");
        }
    }

    private void requireManagePermission(LegalDocument document) {
        if (SecurityUtils.hasAnyRole(Role.SUPER_ADMIN, Role.FIRM_ADMIN)) {
            return;
        }
        boolean uploader = document.getUploadedBy() != null
                && Objects.equals(document.getUploadedBy().getId(), SecurityUtils.currentUserId());
        if (!uploader) {
            throw ApiException.forbidden("Only the uploader or an administrator can manage this document");
        }
    }

    private Client resolveClient(Long clientId, LegalCase legalCase) {
        if (clientId != null) {
            Client client = clientRepository.findById(clientId)
                    .orElseThrow(() -> ApiException.notFound("Client not found"));
            if (legalCase != null && !Objects.equals(client.getId(), legalCase.getClient().getId())) {
                throw ApiException.badRequest("Document client does not match the selected case");
            }
            return client;
        }
        return legalCase == null ? null : legalCase.getClient();
    }

    private void logAccess(LegalDocument document, User user, String action, String ipAddress) {
        DocumentAccessLog log = new DocumentAccessLog();
        log.setDocument(document);
        log.setUser(user);
        log.setAction(action);
        log.setIpAddress(ipAddress);
        log.setOccurredAt(Instant.now());
        accessLogRepository.save(log);
    }

    private Client currentClient() {
        return clientRepository.findByUserId(SecurityUtils.currentUserId())
                .orElseThrow(() -> ApiException.notFound("No client profile is linked to this account"));
    }

    private User currentUser() {
        return userRepository.findById(SecurityUtils.currentUserId())
                .orElseThrow(() -> ApiException.notFound("Current user not found"));
    }

    private void requireStaff() {
        if (SecurityUtils.isClient()) {
            throw ApiException.forbidden("Clients cannot upload or manage firm documents");
        }
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
