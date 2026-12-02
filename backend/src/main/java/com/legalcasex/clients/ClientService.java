package com.legalcasex.clients;

import com.legalcasex.audit.AuditService;
import com.legalcasex.cases.repository.CaseRepository;
import com.legalcasex.clients.dto.ClientDtos.ClientRequest;
import com.legalcasex.clients.dto.ClientDtos.ClientResponse;
import com.legalcasex.clients.dto.ClientDtos.ClientSummary;
import com.legalcasex.clients.dto.ClientDtos.CommunicationRequest;
import com.legalcasex.clients.dto.ClientDtos.CommunicationResponse;
import com.legalcasex.clients.entity.Client;
import com.legalcasex.clients.entity.CommunicationLog;
import com.legalcasex.clients.repository.ClientRepository;
import com.legalcasex.clients.repository.CommunicationLogRepository;
import com.legalcasex.common.ApiException;
import com.legalcasex.common.PageResponse;
import com.legalcasex.common.enums.Enums.CaseStatus;
import com.legalcasex.common.enums.Enums.ClientStatus;
import com.legalcasex.common.enums.Enums.ClientType;
import com.legalcasex.lawyers.entity.Lawyer;
import com.legalcasex.lawyers.repository.LawyerRepository;
import com.legalcasex.security.SecurityUtils;
import com.legalcasex.users.entity.User;
import com.legalcasex.users.repository.UserRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;

@Service
public class ClientService {

    private static final EnumSet<CaseStatus> CLOSED_STATUSES = EnumSet.of(CaseStatus.CLOSED, CaseStatus.JUDGMENT);

    private final ClientRepository clientRepository;
    private final CommunicationLogRepository communicationRepository;
    private final CaseRepository caseRepository;
    private final LawyerRepository lawyerRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;

    public ClientService(ClientRepository clientRepository,
                         CommunicationLogRepository communicationRepository,
                         CaseRepository caseRepository,
                         LawyerRepository lawyerRepository,
                         UserRepository userRepository,
                         AuditService auditService) {
        this.clientRepository = clientRepository;
        this.communicationRepository = communicationRepository;
        this.caseRepository = caseRepository;
        this.lawyerRepository = lawyerRepository;
        this.userRepository = userRepository;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public PageResponse<ClientResponse> list(String keyword, ClientType type, ClientStatus status,
                                             int page, int size) {
        if (SecurityUtils.isClient()) {
            Client own = requireOwnClient();
            return new PageResponse<>(List.of(toResponse(own)), 0, 1, 1, 1, true, true);
        }
        var pageable = PageRequest.of(page, Math.min(Math.max(size, 1), 100), Sort.by("name").ascending());
        return PageResponse.from(clientRepository.search(blankToNull(keyword), type, status, pageable),
                this::toResponse);
    }

    @Transactional(readOnly = true)
    public ClientResponse get(Long id) {
        return toResponse(requireAccessible(id));
    }

    @Transactional(readOnly = true)
    public ClientResponse getMine() {
        return toResponse(requireOwnClient());
    }

    @Transactional(readOnly = true)
    public List<ClientSummary> summaries() {
        if (SecurityUtils.isClient()) {
            return List.of(ClientSummary.from(requireOwnClient()));
        }
        return clientRepository.findAll(Sort.by("name")).stream().map(ClientSummary::from).toList();
    }

    @Transactional
    public ClientResponse create(ClientRequest request) {
        if (SecurityUtils.isClient()) {
            throw ApiException.forbidden("Clients cannot create client records");
        }
        if (clientRepository.existsByEmailIgnoreCase(request.email())) {
            throw ApiException.conflict("A client with this email already exists");
        }
        Client client = new Client();
        apply(client, request);
        client.setClientCode(nextClientCode());
        client.setOnboardedDate(LocalDate.now());
        client.setStatus(request.status() == null ? ClientStatus.ACTIVE : request.status());
        client.setCreatedBy(currentUser());
        clientRepository.save(client);
        auditService.record("CLIENT_CREATED", "Client", client.getId(), "Created client " + client.getName());
        return toResponse(client);
    }

    @Transactional
    public ClientResponse update(Long id, ClientRequest request) {
        Client client = requireAccessible(id);
        if (SecurityUtils.isClient()) {
            throw ApiException.forbidden("Clients cannot edit client records");
        }
        apply(client, request);
        if (request.status() != null) {
            client.setStatus(request.status());
        }
        clientRepository.save(client);
        auditService.record("CLIENT_UPDATED", "Client", client.getId(), "Updated client " + client.getName());
        return toResponse(client);
    }

    @Transactional
    public void archive(Long id) {
        if (SecurityUtils.isClient()) {
            throw ApiException.forbidden("Clients cannot archive client records");
        }
        Client client = clientRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Client not found"));
        client.setStatus(ClientStatus.ARCHIVED);
        clientRepository.save(client);
        auditService.record("CLIENT_ARCHIVED", "Client", client.getId(), "Archived client " + client.getName());
    }

    @Transactional(readOnly = true)
    public PageResponse<CommunicationResponse> communications(Long clientId, int page, int size) {
        requireAccessible(clientId);
        var result = communicationRepository.findByClientIdOrderByOccurredAtDesc(clientId,
                PageRequest.of(page, Math.min(size, 100)));
        return PageResponse.from(result, CommunicationResponse::from);
    }

    @Transactional
    public CommunicationResponse addCommunication(Long clientId, CommunicationRequest request) {
        if (SecurityUtils.isClient()) {
            throw ApiException.forbidden("Clients cannot record firm communication logs");
        }
        Client client = requireAccessible(clientId);
        CommunicationLog log = new CommunicationLog();
        log.setClient(client);
        log.setChannel(request.channel());
        log.setSubject(request.subject());
        log.setSummary(request.summary());
        log.setOccurredAt(request.occurredAt() == null ? Instant.now() : request.occurredAt());
        log.setRecordedBy(currentUser());
        communicationRepository.save(log);
        auditService.record("CLIENT_COMMUNICATION_LOGGED", "Client", clientId,
                "Communication: " + request.subject());
        return CommunicationResponse.from(log);
    }

    @Transactional(readOnly = true)
    public Client requireOwnClient() {
        Long userId = SecurityUtils.currentUserId();
        return clientRepository.findByUserId(userId)
                .orElseThrow(() -> ApiException.notFound("No client profile is linked to this account"));
    }

    @Transactional(readOnly = true)
    public Client requireAccessible(Long id) {
        Client client = clientRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Client not found"));
        if (SecurityUtils.isClient()) {
            Long userId = client.getUser() == null ? null : client.getUser().getId();
            if (!Objects.equals(userId, SecurityUtils.currentUserId())) {
                throw ApiException.forbidden("You can only access your own client record");
            }
        }
        return client;
    }

    public ClientResponse toResponse(Client client) {
        long total = caseRepository.countByClientId(client.getId());
        long active = caseRepository.countByClientIdAndStatusNotIn(client.getId(), CLOSED_STATUSES);
        return ClientResponse.from(client, total, active);
    }

    private void apply(Client client, ClientRequest request) {
        client.setType(request.type());
        client.setName(request.name());
        client.setContactPerson(request.contactPerson());
        client.setEmail(request.email());
        client.setPhone(request.phone());
        client.setAlternatePhone(request.alternatePhone());
        client.setAddressLine1(request.addressLine1());
        client.setAddressLine2(request.addressLine2());
        client.setCity(request.city());
        client.setState(request.state());
        client.setPostalCode(request.postalCode());
        client.setCountry(request.country() == null ? "India" : request.country());
        client.setTaxId(request.taxId());
        client.setNotes(request.notes());
        Lawyer lawyer = null;
        if (request.assignedLawyerId() != null) {
            lawyer = lawyerRepository.findById(request.assignedLawyerId())
                    .orElseThrow(() -> ApiException.notFound("Assigned lawyer not found"));
        }
        client.setAssignedLawyer(lawyer);
    }

    private String nextClientCode() {
        long next = clientRepository.count() + 1001;
        String code = "CL-" + String.format("%05d", next);
        while (clientRepository.findByClientCode(code).isPresent()) {
            next++;
            code = "CL-" + String.format("%05d", next);
        }
        return code;
    }

    private User currentUser() {
        return userRepository.findById(SecurityUtils.currentUserId())
                .orElseThrow(() -> ApiException.notFound("Current user not found"));
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
