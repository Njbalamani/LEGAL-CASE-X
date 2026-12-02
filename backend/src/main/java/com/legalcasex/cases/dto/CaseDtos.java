package com.legalcasex.cases.dto;

import com.legalcasex.cases.entity.CaseTimeline;
import com.legalcasex.cases.entity.LegalCase;
import com.legalcasex.common.enums.Enums.CaseCategory;
import com.legalcasex.common.enums.Enums.CasePriority;
import com.legalcasex.common.enums.Enums.CaseStatus;
import com.legalcasex.common.enums.Enums.CaseType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;

public final class CaseDtos {

    private CaseDtos() {
    }

    public record CaseRequest(
            @NotBlank @Size(max = 220) String title,
            @NotNull CaseCategory category,
            @NotNull CaseType type,
            CaseStatus status,
            @NotNull CasePriority priority,
            @Size(max = 4000) String description,
            LocalDate filingDate,
            @NotNull Long clientId,
            Long leadLawyerId,
            Long courtId,
            @Size(max = 200) String opposingPartyName,
            @Size(max = 200) String opposingPartyContact,
            @Size(max = 200) String opposingCounsel,
            @Size(max = 2000) String notes
    ) {
    }

    public record CaseResponse(
            Long id, String caseNumber, String title, CaseCategory category, CaseType type,
            CaseStatus status, CasePriority priority, String description, LocalDate filingDate,
            LocalDate closingDate, Long clientId, String clientName, String clientCode,
            Long leadLawyerId, String leadLawyerName, Long courtId, String courtName,
            String opposingPartyName, String opposingPartyContact, String opposingCounsel,
            LocalDateTime nextHearingDate, String notes, Instant createdAt, Instant updatedAt
    ) {
        public static CaseResponse from(LegalCase c) {
            return new CaseResponse(
                    c.getId(), c.getCaseNumber(), c.getTitle(), c.getCategory(), c.getType(),
                    c.getStatus(), c.getPriority(), c.getDescription(), c.getFilingDate(),
                    c.getClosingDate(), c.getClient().getId(), c.getClient().getName(),
                    c.getClient().getClientCode(),
                    c.getLeadLawyer() == null ? null : c.getLeadLawyer().getId(),
                    c.getLeadLawyer() == null ? null : c.getLeadLawyer().getUser().getFullName(),
                    c.getCourt() == null ? null : c.getCourt().getId(),
                    c.getCourt() == null ? null : c.getCourt().getName(),
                    c.getOpposingPartyName(), c.getOpposingPartyContact(), c.getOpposingCounsel(),
                    c.getNextHearingDate(), c.getNotes(), c.getCreatedAt(), c.getUpdatedAt());
        }
    }

    public record CaseSummary(Long id, String caseNumber, String title, CaseStatus status,
                              CasePriority priority, String clientName, LocalDateTime nextHearingDate) {
        public static CaseSummary from(LegalCase c) {
            return new CaseSummary(c.getId(), c.getCaseNumber(), c.getTitle(), c.getStatus(),
                    c.getPriority(), c.getClient().getName(), c.getNextHearingDate());
        }
    }

    public record TimelineResponse(Long id, String action, String description, String actorName,
                                   Instant occurredAt) {
        public static TimelineResponse from(CaseTimeline t) {
            return new TimelineResponse(t.getId(), t.getAction(), t.getDescription(),
                    t.getActorName(), t.getOccurredAt());
        }
    }

    public record StatusUpdateRequest(@NotNull CaseStatus status, @Size(max = 1000) String note) {
    }

    public record AssignLawyerRequest(Long lawyerId) {
    }
}
