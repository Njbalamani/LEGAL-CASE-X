package com.legalcasex.hearings.dto;

import com.legalcasex.common.enums.Enums.HearingStatus;
import com.legalcasex.hearings.entity.Hearing;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public final class HearingDtos {

    private HearingDtos() {
    }

    public record HearingRequest(
            @NotNull Long caseId,
            Long courtId,
            @NotNull LocalDateTime hearingDate,
            @NotBlank @Size(max = 250) String purpose,
            HearingStatus status,
            @Size(max = 2000) String notes
    ) {
    }

    public record HearingOutcomeRequest(
            @NotNull HearingStatus status,
            @Size(max = 4000) String outcome,
            LocalDateTime nextHearingDate,
            @Size(max = 2000) String notes
    ) {
    }

    public record HearingResponse(
            Long id, Long caseId, String caseNumber, String caseTitle, Long clientId, String clientName,
            Long lawyerId, String lawyerName, Long courtId, String courtName,
            LocalDateTime hearingDate, String purpose, HearingStatus status, String outcome,
            LocalDateTime nextHearingDate, boolean reminderSent, String notes
    ) {
        public static HearingResponse from(Hearing h) {
            return new HearingResponse(
                    h.getId(), h.getLegalCase().getId(), h.getLegalCase().getCaseNumber(),
                    h.getLegalCase().getTitle(), h.getLegalCase().getClient().getId(),
                    h.getLegalCase().getClient().getName(),
                    h.getLegalCase().getLeadLawyer() == null ? null : h.getLegalCase().getLeadLawyer().getId(),
                    h.getLegalCase().getLeadLawyer() == null ? null
                            : h.getLegalCase().getLeadLawyer().getUser().getFullName(),
                    h.getCourt() == null ? null : h.getCourt().getId(),
                    h.getCourt() == null ? null : h.getCourt().getName(),
                    h.getHearingDate(), h.getPurpose(), h.getStatus(), h.getOutcome(),
                    h.getNextHearingDate(), h.isReminderSent(), h.getNotes());
        }
    }
}
