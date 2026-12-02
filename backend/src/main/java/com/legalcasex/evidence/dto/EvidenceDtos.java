package com.legalcasex.evidence.dto;

import com.legalcasex.common.enums.Enums.EvidenceCategory;
import com.legalcasex.common.enums.Enums.EvidenceStatus;
import com.legalcasex.evidence.entity.Evidence;
import com.legalcasex.evidence.entity.EvidenceCustodyLog;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.LocalDate;

public final class EvidenceDtos {

    private EvidenceDtos() {
    }

    public record EvidenceResponse(
            Long id, String evidenceCode, Long caseId, String caseNumber, String caseTitle,
            EvidenceCategory category, EvidenceStatus status, String title, String description,
            LocalDate collectedDate, LocalDate submittedDate, String location, String originalName,
            String contentType, long sizeBytes, String checksum, String notes,
            String registeredByName, String submittedByName, Instant createdAt
    ) {
        public static EvidenceResponse from(Evidence e) {
            return new EvidenceResponse(e.getId(), e.getEvidenceCode(), e.getLegalCase().getId(),
                    e.getLegalCase().getCaseNumber(), e.getLegalCase().getTitle(), e.getCategory(),
                    e.getStatus(), e.getTitle(), e.getDescription(), e.getCollectedDate(),
                    e.getSubmittedDate(), e.getLocation(), e.getOriginalName(), e.getContentType(),
                    e.getSizeBytes(), e.getChecksum(), e.getNotes(),
                    e.getRegisteredBy() == null ? null : e.getRegisteredBy().getFullName(),
                    e.getSubmittedBy() == null ? null : e.getSubmittedBy().getFullName(),
                    e.getCreatedAt());
        }
    }

    public record CustodyRequest(
            @NotBlank @Size(max = 60) String action,
            @Size(max = 2000) String notes
    ) {
    }

    public record CustodyResponse(Long id, String action, String notes, String ipAddress,
                                  String actorName, Instant occurredAt) {
        public static CustodyResponse from(EvidenceCustodyLog log) {
            return new CustodyResponse(log.getId(), log.getAction(), log.getNotes(), log.getIpAddress(),
                    log.getActor() == null ? "System" : log.getActor().getFullName(), log.getOccurredAt());
        }
    }

    public record EvidenceStatusRequest(
            @NotNull EvidenceStatus status,
            @Size(max = 2000) String notes
    ) {
    }

    public record EvidenceDownload(org.springframework.core.io.Resource resource, String contentType,
                                   String fileName) {
    }
}
