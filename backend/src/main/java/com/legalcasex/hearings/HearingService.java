package com.legalcasex.hearings;

import com.legalcasex.audit.AuditService;
import com.legalcasex.cases.CaseService;
import com.legalcasex.cases.entity.LegalCase;
import com.legalcasex.cases.repository.CaseRepository;
import com.legalcasex.clients.entity.Client;
import com.legalcasex.clients.repository.ClientRepository;
import com.legalcasex.common.ApiException;
import com.legalcasex.common.PageResponse;
import com.legalcasex.common.enums.Enums.HearingStatus;
import com.legalcasex.courts.entity.Court;
import com.legalcasex.courts.repository.CourtRepository;
import com.legalcasex.hearings.dto.HearingDtos.HearingOutcomeRequest;
import com.legalcasex.hearings.dto.HearingDtos.HearingRequest;
import com.legalcasex.hearings.dto.HearingDtos.HearingResponse;
import com.legalcasex.hearings.entity.Hearing;
import com.legalcasex.hearings.repository.HearingRepository;
import com.legalcasex.security.SecurityUtils;
import com.legalcasex.users.repository.UserRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

@Service
public class HearingService {

    private final HearingRepository hearingRepository;
    private final CaseRepository caseRepository;
    private final CourtRepository courtRepository;
    private final ClientRepository clientRepository;
    private final UserRepository userRepository;
    private final CaseService caseService;
    private final AuditService auditService;
    private final com.legalcasex.notifications.NotificationService notificationService;

    public HearingService(HearingRepository hearingRepository,
                          CaseRepository caseRepository,
                          CourtRepository courtRepository,
                          ClientRepository clientRepository,
                          UserRepository userRepository,
                          CaseService caseService,
                          AuditService auditService,
                          com.legalcasex.notifications.NotificationService notificationService) {
        this.hearingRepository = hearingRepository;
        this.caseRepository = caseRepository;
        this.courtRepository = courtRepository;
        this.clientRepository = clientRepository;
        this.userRepository = userRepository;
        this.caseService = caseService;
        this.auditService = auditService;
        this.notificationService = notificationService;
    }

    @Transactional(readOnly = true)
    public PageResponse<HearingResponse> list(String keyword, HearingStatus status, Long caseId,
                                              Long lawyerId, int page, int size) {
        Long clientId = SecurityUtils.isClient() ? currentClient().getId() : null;
        var pageable = PageRequest.of(page, Math.min(Math.max(size, 1), 100),
                Sort.by(Sort.Direction.ASC, "hearingDate"));
        var result = hearingRepository.search(blankToNull(keyword), status, caseId, lawyerId, clientId, pageable);
        return PageResponse.from(result, HearingResponse::from);
    }

    @Transactional(readOnly = true)
    public List<HearingResponse> calendar(LocalDateTime from, LocalDateTime to, Long lawyerId) {
        Long clientId = SecurityUtils.isClient() ? currentClient().getId() : null;
        return hearingRepository.calendar(from, to, lawyerId, clientId).stream()
                .map(HearingResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<HearingResponse> upcoming(int limit) {
        Long clientId = SecurityUtils.isClient() ? currentClient().getId() : null;
        Long lawyerId = SecurityUtils.isClient() ? null : null;
        return hearingRepository.upcoming(HearingStatus.SCHEDULED, LocalDateTime.now(), lawyerId, clientId,
                        PageRequest.of(0, Math.min(Math.max(limit, 1), 50)))
                .stream().map(HearingResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public HearingResponse get(Long id) {
        return HearingResponse.from(requireAccessible(id));
    }

    @Transactional
    public HearingResponse create(HearingRequest request) {
        requireStaff();
        LegalCase legalCase = caseService.requireAccessible(request.caseId());
        Court court = null;
        if (request.courtId() != null) {
            court = courtRepository.findById(request.courtId())
                    .orElseThrow(() -> ApiException.notFound("Court not found"));
        } else if (legalCase.getCourt() != null) {
            court = legalCase.getCourt();
        }
        Hearing hearing = new Hearing();
        hearing.setLegalCase(legalCase);
        hearing.setCourt(court);
        hearing.setHearingDate(request.hearingDate());
        hearing.setPurpose(request.purpose());
        hearing.setStatus(request.status() == null ? HearingStatus.SCHEDULED : request.status());
        hearing.setNotes(request.notes());
        hearing.setCreatedBy(userRepository.findById(SecurityUtils.currentUserId()).orElse(null));
        hearingRepository.save(hearing);
        updateCaseNextHearing(legalCase, request.hearingDate());
        caseService.addTimeline(legalCase, "HEARING_SCHEDULED",
                "Hearing scheduled for " + request.hearingDate() + " - " + request.purpose());
        auditService.record("HEARING_SCHEDULED", "Hearing", hearing.getId(),
                "Hearing for case " + legalCase.getCaseNumber());
        notifyHearing(legalCase, hearing, "Hearing scheduled");
        return HearingResponse.from(hearing);
    }

    @Transactional
    public HearingResponse update(Long id, HearingRequest request) {
        requireStaff();
        Hearing hearing = requireAccessible(id);
        LegalCase legalCase = caseService.requireAccessible(request.caseId());
        Court court = null;
        if (request.courtId() != null) {
            court = courtRepository.findById(request.courtId())
                    .orElseThrow(() -> ApiException.notFound("Court not found"));
        }
        hearing.setLegalCase(legalCase);
        hearing.setCourt(court);
        hearing.setHearingDate(request.hearingDate());
        hearing.setPurpose(request.purpose());
        if (request.status() != null) {
            hearing.setStatus(request.status());
        }
        hearing.setNotes(request.notes());
        hearingRepository.save(hearing);
        updateCaseNextHearing(legalCase, request.hearingDate());
        caseService.addTimeline(legalCase, "HEARING_UPDATED", "Hearing updated: " + request.purpose());
        auditService.record("HEARING_UPDATED", "Hearing", hearing.getId(), "Hearing updated");
        return HearingResponse.from(hearing);
    }

    @Transactional
    public HearingResponse recordOutcome(Long id, HearingOutcomeRequest request) {
        requireStaff();
        Hearing hearing = requireAccessible(id);
        hearing.setStatus(request.status());
        hearing.setOutcome(request.outcome());
        hearing.setNextHearingDate(request.nextHearingDate());
        if (request.notes() != null) {
            hearing.setNotes(request.notes());
        }
        hearingRepository.save(hearing);
        LegalCase legalCase = hearing.getLegalCase();
        if (request.nextHearingDate() != null) {
            updateCaseNextHearing(legalCase, request.nextHearingDate());
        } else {
            recalculateNextHearing(legalCase);
        }
        caseService.addTimeline(legalCase, "HEARING_OUTCOME",
                "Hearing outcome recorded: " + request.status()
                        + (request.outcome() == null ? "" : " - " + request.outcome()));
        auditService.record("HEARING_OUTCOME_RECORDED", "Hearing", hearing.getId(),
                "Outcome " + request.status());
        notifyHearing(legalCase, hearing, "Hearing outcome recorded");
        return HearingResponse.from(hearing);
    }

    @Transactional
    public Hearing requireAccessible(Long id) {
        Hearing hearing = hearingRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Hearing not found"));
        if (SecurityUtils.isClient()) {
            Client own = currentClient();
            if (!Objects.equals(hearing.getLegalCase().getClient().getId(), own.getId())) {
                throw ApiException.forbidden("You can only access hearings for your own cases");
            }
        }
        return hearing;
    }

    @Transactional
    public List<Hearing> dueReminders(LocalDateTime from, LocalDateTime to) {
        return hearingRepository.findByStatusAndHearingDateBetweenAndReminderSentFalse(
                HearingStatus.SCHEDULED, from, to);
    }

    @Transactional
    public void markReminderSent(Hearing hearing) {
        hearing.setReminderSent(true);
        hearingRepository.save(hearing);
    }

    private void updateCaseNextHearing(LegalCase legalCase, LocalDateTime candidate) {
        if (legalCase.getNextHearingDate() == null || candidate.isBefore(legalCase.getNextHearingDate())) {
            legalCase.setNextHearingDate(candidate);
            caseRepository.save(legalCase);
        }
    }

    private void recalculateNextHearing(LegalCase legalCase) {
        var next = hearingRepository.findFirstByLegalCaseIdAndStatusAndHearingDateAfterOrderByHearingDateAsc(
                legalCase.getId(), HearingStatus.SCHEDULED, LocalDateTime.now());
        legalCase.setNextHearingDate(next.map(Hearing::getHearingDate).orElse(null));
        caseRepository.save(legalCase);
    }

    private void notifyHearing(LegalCase legalCase, Hearing hearing, String title) {
        String message = "Case " + legalCase.getCaseNumber() + " - " + hearing.getPurpose()
                + " on " + hearing.getHearingDate();
        if (legalCase.getLeadLawyer() != null) {
            notificationService.notifyUser(legalCase.getLeadLawyer().getUser().getId(), title, message,
                    com.legalcasex.common.enums.Enums.NotificationType.HEARING_REMINDER,
                    "/hearings");
        }
        if (legalCase.getClient().getUser() != null) {
            notificationService.notifyUser(legalCase.getClient().getUser().getId(), title, message,
                    com.legalcasex.common.enums.Enums.NotificationType.HEARING_REMINDER,
                    "/hearings");
        }
    }

    private Client currentClient() {
        return clientRepository.findByUserId(SecurityUtils.currentUserId())
                .orElseThrow(() -> ApiException.notFound("No client profile is linked to this account"));
    }

    private void requireStaff() {
        if (SecurityUtils.isClient()) {
            throw ApiException.forbidden("Clients cannot modify hearing records");
        }
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
