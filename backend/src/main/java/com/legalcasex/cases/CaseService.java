package com.legalcasex.cases;

import com.legalcasex.audit.AuditService;
import com.legalcasex.cases.dto.CaseDtos.AssignLawyerRequest;
import com.legalcasex.cases.dto.CaseDtos.CaseRequest;
import com.legalcasex.cases.dto.CaseDtos.CaseResponse;
import com.legalcasex.cases.dto.CaseDtos.CaseSummary;
import com.legalcasex.cases.dto.CaseDtos.StatusUpdateRequest;
import com.legalcasex.cases.dto.CaseDtos.TimelineResponse;
import com.legalcasex.cases.entity.CaseTimeline;
import com.legalcasex.cases.entity.LegalCase;
import com.legalcasex.cases.repository.CaseRepository;
import com.legalcasex.cases.repository.CaseTimelineRepository;
import com.legalcasex.clients.entity.Client;
import com.legalcasex.clients.repository.ClientRepository;
import com.legalcasex.common.ApiException;
import com.legalcasex.common.PageResponse;
import com.legalcasex.common.enums.Enums.CaseCategory;
import com.legalcasex.common.enums.Enums.CaseStatus;
import com.legalcasex.courts.entity.Court;
import com.legalcasex.courts.repository.CourtRepository;
import com.legalcasex.lawyers.entity.Lawyer;
import com.legalcasex.lawyers.repository.LawyerRepository;
import com.legalcasex.security.SecurityUtils;
import com.legalcasex.users.entity.User;
import com.legalcasex.users.repository.UserRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.Year;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;

@Service
public class CaseService {

    private static final EnumSet<CaseStatus> CLOSED_STATUSES = EnumSet.of(CaseStatus.CLOSED, CaseStatus.JUDGMENT);

    private final CaseRepository caseRepository;
    private final CaseTimelineRepository timelineRepository;
    private final ClientRepository clientRepository;
    private final LawyerRepository lawyerRepository;
    private final CourtRepository courtRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;
    private final com.legalcasex.notifications.NotificationService notificationService;

    public CaseService(CaseRepository caseRepository,
                       CaseTimelineRepository timelineRepository,
                       ClientRepository clientRepository,
                       LawyerRepository lawyerRepository,
                       CourtRepository courtRepository,
                       UserRepository userRepository,
                       AuditService auditService,
                       com.legalcasex.notifications.NotificationService notificationService) {
        this.caseRepository = caseRepository;
        this.timelineRepository = timelineRepository;
        this.clientRepository = clientRepository;
        this.lawyerRepository = lawyerRepository;
        this.courtRepository = courtRepository;
        this.userRepository = userRepository;
        this.auditService = auditService;
        this.notificationService = notificationService;
    }

    @Transactional(readOnly = true)
    public PageResponse<CaseResponse> list(String keyword, CaseStatus status, CaseCategory category,
                                           Long clientId, Long lawyerId, Long courtId, int page, int size) {
        Long effectiveClientId = clientId;
        if (SecurityUtils.isClient()) {
            effectiveClientId = currentClient().getId();
        }
        var pageable = PageRequest.of(page, Math.min(Math.max(size, 1), 100),
                Sort.by(Sort.Direction.DESC, "createdAt"));
        var result = caseRepository.search(blankToNull(keyword), status, category,
                effectiveClientId, lawyerId, courtId, pageable);
        return PageResponse.from(result, CaseResponse::from);
    }

    @Transactional(readOnly = true)
    public List<CaseSummary> options() {
        Long clientId = SecurityUtils.isClient() ? currentClient().getId() : null;
        var page = caseRepository.search(null, null, null, clientId, null, null,
                PageRequest.of(0, 200, Sort.by(Sort.Direction.DESC, "createdAt")));
        return page.getContent().stream().map(CaseSummary::from).toList();
    }

    @Transactional(readOnly = true)
    public CaseResponse get(Long id) {
        return CaseResponse.from(requireAccessible(id));
    }

    @Transactional
    public CaseResponse create(CaseRequest request) {
        requireStaff();
        Client client = clientRepository.findById(request.clientId())
                .orElseThrow(() -> ApiException.notFound("Client not found"));
        LegalCase legalCase = new LegalCase();
        legalCase.setCaseNumber(nextCaseNumber());
        apply(legalCase, request, client);
        legalCase.setCreatedBy(currentUser());
        if (legalCase.getFilingDate() == null) {
            legalCase.setFilingDate(LocalDate.now());
        }
        legalCase.setStatus(request.status() == null ? CaseStatus.INTAKE : request.status());
        caseRepository.save(legalCase);
        addTimeline(legalCase, "CASE_REGISTERED", "Case registered as " + legalCase.getCaseNumber());
        auditService.record("CASE_CREATED", "LegalCase", legalCase.getId(),
                "Created case " + legalCase.getCaseNumber());
        notifyLeadLawyer(legalCase, "Case assigned",
                "You have been assigned to case " + legalCase.getCaseNumber() + " - " + legalCase.getTitle());
        notifyClientUser(legalCase, "Case registered",
                "Your case " + legalCase.getCaseNumber() + " has been registered");
        return CaseResponse.from(legalCase);
    }

    @Transactional
    public CaseResponse update(Long id, CaseRequest request) {
        requireStaff();
        LegalCase legalCase = requireAccessible(id);
        Client client = clientRepository.findById(request.clientId())
                .orElseThrow(() -> ApiException.notFound("Client not found"));
        Long previousLawyerId = legalCase.getLeadLawyer() == null ? null : legalCase.getLeadLawyer().getId();
        apply(legalCase, request, client);
        if (request.status() != null) {
            legalCase.setStatus(request.status());
        }
        caseRepository.save(legalCase);
        Long newLawyerId = legalCase.getLeadLawyer() == null ? null : legalCase.getLeadLawyer().getId();
        if (!Objects.equals(previousLawyerId, newLawyerId)) {
            addTimeline(legalCase, "LAWYER_ASSIGNED", newLawyerId == null ? "Lead lawyer removed"
                    : "Lead lawyer assigned: " + legalCase.getLeadLawyer().getUser().getFullName());
        }
        addTimeline(legalCase, "CASE_UPDATED", "Case details updated");
        auditService.record("CASE_UPDATED", "LegalCase", legalCase.getId(),
                "Updated case " + legalCase.getCaseNumber());
        return CaseResponse.from(legalCase);
    }

    @Transactional
    public CaseResponse updateStatus(Long id, StatusUpdateRequest request) {
        requireStaff();
        LegalCase legalCase = requireAccessible(id);
        legalCase.setStatus(request.status());
        if (CLOSED_STATUSES.contains(request.status())) {
            legalCase.setClosingDate(LocalDate.now());
        } else {
            legalCase.setClosingDate(null);
        }
        caseRepository.save(legalCase);
        addTimeline(legalCase, "STATUS_CHANGED",
                "Status changed to " + request.status() + (request.note() == null ? "" : ": " + request.note()));
        auditService.record("CASE_STATUS_CHANGED", "LegalCase", legalCase.getId(),
                "Status " + request.status());
        notifyClientUser(legalCase, "Case status updated",
                "Case " + legalCase.getCaseNumber() + " is now " + request.status());
        return CaseResponse.from(legalCase);
    }

    @Transactional
    public CaseResponse assignLawyer(Long id, AssignLawyerRequest request) {
        requireStaff();
        LegalCase legalCase = requireAccessible(id);
        Lawyer lawyer = null;
        if (request.lawyerId() != null) {
            lawyer = lawyerRepository.findById(request.lawyerId())
                    .orElseThrow(() -> ApiException.notFound("Lawyer not found"));
        }
        legalCase.setLeadLawyer(lawyer);
        caseRepository.save(legalCase);
        addTimeline(legalCase, "LAWYER_ASSIGNED",
                lawyer == null ? "Lead lawyer removed" : "Lead lawyer assigned: " + lawyer.getUser().getFullName());
        auditService.record("CASE_LAWYER_ASSIGNED", "LegalCase", legalCase.getId(),
                lawyer == null ? "Unassigned" : "Assigned to " + lawyer.getUser().getFullName());
        notifyLeadLawyer(legalCase, "Case assigned",
                "You have been assigned to case " + legalCase.getCaseNumber() + " - " + legalCase.getTitle());
        return CaseResponse.from(legalCase);
    }

    @Transactional(readOnly = true)
    public PageResponse<TimelineResponse> timeline(Long id, int page, int size) {
        requireAccessible(id);
        var result = timelineRepository.findByLegalCaseIdOrderByOccurredAtDesc(id,
                PageRequest.of(page, Math.min(size, 100)));
        return PageResponse.from(result, TimelineResponse::from);
    }

    @Transactional(readOnly = true)
    public LegalCase requireAccessible(Long id) {
        LegalCase legalCase = caseRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Case not found"));
        if (SecurityUtils.isClient()) {
            Client own = currentClient();
            if (!Objects.equals(legalCase.getClient().getId(), own.getId())) {
                throw ApiException.forbidden("You can only access cases linked to your client account");
            }
        }
        return legalCase;
    }

    @Transactional
    public void addTimeline(LegalCase legalCase, String action, String description) {
        CaseTimeline timeline = new CaseTimeline();
        timeline.setLegalCase(legalCase);
        timeline.setAction(action);
        timeline.setDescription(description);
        timeline.setOccurredAt(java.time.Instant.now());
        if (SecurityUtils.currentUser() != null) {
            User actor = currentUser();
            timeline.setActor(actor);
            timeline.setActorName(actor.getFullName());
        }
        timelineRepository.save(timeline);
    }

    private void apply(LegalCase legalCase, CaseRequest request, Client client) {
        legalCase.setTitle(request.title());
        legalCase.setCategory(request.category());
        legalCase.setType(request.type());
        legalCase.setPriority(request.priority());
        legalCase.setDescription(request.description());
        legalCase.setFilingDate(request.filingDate());
        legalCase.setClient(client);
        legalCase.setOpposingPartyName(request.opposingPartyName());
        legalCase.setOpposingPartyContact(request.opposingPartyContact());
        legalCase.setOpposingCounsel(request.opposingCounsel());
        legalCase.setNotes(request.notes());
        legalCase.setLeadLawyer(request.leadLawyerId() == null ? null
                : lawyerRepository.findById(request.leadLawyerId())
                .orElseThrow(() -> ApiException.notFound("Lawyer not found")));
        legalCase.setCourt(request.courtId() == null ? null
                : courtRepository.findById(request.courtId())
                .orElseThrow(() -> ApiException.notFound("Court not found")));
    }

    private String nextCaseNumber() {
        int year = Year.now().getValue();
        long next = caseRepository.count() + 1001;
        String number = "LCX-" + year + "-" + String.format("%05d", next);
        while (caseRepository.existsByCaseNumber(number)) {
            next++;
            number = "LCX-" + year + "-" + String.format("%05d", next);
        }
        return number;
    }

    private Client currentClient() {
        return clientRepository.findByUserId(SecurityUtils.currentUserId())
                .orElseThrow(() -> ApiException.notFound("No client profile is linked to this account"));
    }

    private User currentUser() {
        return userRepository.findById(SecurityUtils.currentUserId())
                .orElseThrow(() -> ApiException.notFound("Current user not found"));
    }

    private void notifyLeadLawyer(LegalCase legalCase, String title, String message) {
        if (legalCase.getLeadLawyer() != null) {
            notificationService.notifyUser(legalCase.getLeadLawyer().getUser().getId(), title, message,
                    com.legalcasex.common.enums.Enums.NotificationType.CASE_UPDATE,
                    "/cases/" + legalCase.getId());
        }
    }

    private void notifyClientUser(LegalCase legalCase, String title, String message) {
        if (legalCase.getClient().getUser() != null) {
            notificationService.notifyUser(legalCase.getClient().getUser().getId(), title, message,
                    com.legalcasex.common.enums.Enums.NotificationType.CASE_UPDATE,
                    "/cases/" + legalCase.getId());
        }
    }

    private void requireStaff() {
        if (SecurityUtils.isClient()) {
            throw ApiException.forbidden("Clients cannot modify case records");
        }
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
