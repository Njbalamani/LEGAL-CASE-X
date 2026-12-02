package com.legalcasex.documents.dto;

import com.legalcasex.common.enums.Enums.DocumentAccessLevel;
import com.legalcasex.common.enums.Enums.DocumentCategory;
import com.legalcasex.documents.entity.DocumentAccessLog;
import com.legalcasex.documents.entity.DocumentVersion;
import com.legalcasex.documents.entity.LegalDocument;

import java.time.Instant;

public final class DocumentDtos {

    private DocumentDtos() {
    }

    public record DocumentResponse(
            Long id, Long caseId, String caseNumber, Long clientId, String clientName,
            DocumentCategory category, DocumentAccessLevel accessLevel, String fileName,
            String originalName, String contentType, long sizeBytes, int version,
            String description, String checksum, String uploadedByName, Instant createdAt
    ) {
        public static DocumentResponse from(LegalDocument d) {
            return new DocumentResponse(
                    d.getId(),
                    d.getLegalCase() == null ? null : d.getLegalCase().getId(),
                    d.getLegalCase() == null ? null : d.getLegalCase().getCaseNumber(),
                    d.getClient() == null ? (d.getLegalCase() == null ? null : d.getLegalCase().getClient().getId())
                            : d.getClient().getId(),
                    d.getClient() == null ? (d.getLegalCase() == null ? null
                            : d.getLegalCase().getClient().getName()) : d.getClient().getName(),
                    d.getCategory(), d.getAccessLevel(), d.getFileName(), d.getOriginalName(),
                    d.getContentType(), d.getSizeBytes(), d.getCurrentVersion(), d.getDescription(),
                    d.getChecksum(), d.getUploadedBy() == null ? null : d.getUploadedBy().getFullName(),
                    d.getCreatedAt());
        }
    }

    public record VersionResponse(Long id, int versionNumber, String originalName, String contentType,
                                  long sizeBytes, String checksum, String notes, String uploadedByName,
                                  Instant createdAt) {
        public static VersionResponse from(DocumentVersion v) {
            return new VersionResponse(v.getId(), v.getVersionNumber(), v.getOriginalName(),
                    v.getContentType(), v.getSizeBytes(), v.getChecksum(), v.getNotes(),
                    v.getUploadedBy() == null ? null : v.getUploadedBy().getFullName(), v.getCreatedAt());
        }
    }

    public record AccessLogResponse(Long id, String userName, String action, String ipAddress,
                                    Instant occurredAt) {
        public static AccessLogResponse from(DocumentAccessLog log) {
            return new AccessLogResponse(log.getId(),
                    log.getUser() == null ? "System" : log.getUser().getFullName(),
                    log.getAction(), log.getIpAddress(), log.getOccurredAt());
        }
    }

    public record DocumentDownload(org.springframework.core.io.Resource resource, String contentType,
                                   String fileName) {
    }
}
