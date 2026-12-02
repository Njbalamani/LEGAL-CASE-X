package com.legalcasex.lawyers;

import com.legalcasex.audit.AuditService;
import com.legalcasex.cases.repository.CaseRepository;
import com.legalcasex.common.ApiException;
import com.legalcasex.common.PageResponse;
import com.legalcasex.common.enums.Enums.AvailabilityStatus;
import com.legalcasex.common.enums.Enums.CaseStatus;
import com.legalcasex.common.enums.Enums.Role;
import com.legalcasex.lawyers.dto.LawyerDtos.AvailabilityRequest;
import com.legalcasex.lawyers.dto.LawyerDtos.LawyerRequest;
import com.legalcasex.lawyers.dto.LawyerDtos.LawyerResponse;
import com.legalcasex.lawyers.entity.Lawyer;
import com.legalcasex.lawyers.repository.LawyerRepository;
import com.legalcasex.security.SecurityUtils;
import com.legalcasex.users.entity.User;
import com.legalcasex.users.repository.UserRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;

@Service
public class LawyerService {

    private static final EnumSet<CaseStatus> CLOSED_STATUSES = EnumSet.of(CaseStatus.CLOSED, CaseStatus.JUDGMENT);

    private final LawyerRepository lawyerRepository;
    private final UserRepository userRepository;
    private final CaseRepository caseRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;

    public LawyerService(LawyerRepository lawyerRepository,
                         UserRepository userRepository,
                         CaseRepository caseRepository,
                         PasswordEncoder passwordEncoder,
                         AuditService auditService) {
        this.lawyerRepository = lawyerRepository;
        this.userRepository = userRepository;
        this.caseRepository = caseRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public PageResponse<LawyerResponse> list(String keyword, String specialization,
                                             AvailabilityStatus availability, int page, int size) {
        var pageable = PageRequest.of(page, Math.min(Math.max(size, 1), 100), Sort.by("id").ascending());
        return PageResponse.from(lawyerRepository.search(blankToNull(keyword), blankToNull(specialization),
                availability, pageable), this::toResponse);
    }

    @Transactional(readOnly = true)
    public List<LawyerResponse> workload() {
        return lawyerRepository.findAll().stream()
                .map(this::toResponse)
                .sorted(Comparator.comparingLong(LawyerResponse::activeCases).reversed())
                .toList();
    }

    @Transactional(readOnly = true)
    public LawyerResponse get(Long id) {
        return toResponse(require(id));
    }

    @Transactional(readOnly = true)
    public LawyerResponse mine() {
        return toResponse(requireMine());
    }

    @Transactional
    public LawyerResponse create(LawyerRequest request) {
        if (!SecurityUtils.hasAnyRole(Role.SUPER_ADMIN, Role.FIRM_ADMIN)) {
            throw ApiException.forbidden("Only administrators can create lawyer profiles");
        }
        if (lawyerRepository.existsByBarNumber(request.barNumber())) {
            throw ApiException.conflict("A lawyer with this bar number already exists");
        }
        User user;
        if (request.userId() != null) {
            user = userRepository.findById(request.userId())
                    .orElseThrow(() -> ApiException.notFound("User not found"));
            if (user.getRole() != Role.ADVOCATE) {
                throw ApiException.badRequest("Linked user must have the ADVOCATE role");
            }
            if (lawyerRepository.findByUserId(user.getId()).isPresent()) {
                throw ApiException.conflict("This user already has a lawyer profile");
            }
        } else {
            if (request.email() == null || request.fullName() == null || request.password() == null) {
                throw ApiException.badRequest("Full name, email and password are required for a new lawyer login");
            }
            if (userRepository.existsByEmailIgnoreCase(request.email())) {
                throw ApiException.conflict("A user with this email already exists");
            }
            user = new User();
            user.setFullName(request.fullName());
            user.setEmail(request.email().toLowerCase());
            user.setPhone(request.phone());
            user.setPasswordHash(passwordEncoder.encode(request.password()));
            user.setRole(Role.ADVOCATE);
            user.setDesignation("Advocate");
            user.setEnabled(true);
            userRepository.save(user);
        }
        Lawyer lawyer = new Lawyer();
        lawyer.setUser(user);
        apply(lawyer, request);
        lawyerRepository.save(lawyer);
        auditService.record("LAWYER_CREATED", "Lawyer", lawyer.getId(),
                "Created lawyer profile for " + user.getFullName());
        return toResponse(lawyer);
    }

    @Transactional
    public LawyerResponse update(Long id, LawyerRequest request) {
        Lawyer lawyer = require(id);
        boolean admin = SecurityUtils.hasAnyRole(Role.SUPER_ADMIN, Role.FIRM_ADMIN);
        if (!admin && !id.equals(SecurityUtils.lawyerIdOrNull())) {
            throw ApiException.forbidden("You can only update your own lawyer profile");
        }
        if (!lawyer.getBarNumber().equals(request.barNumber())
                && lawyerRepository.existsByBarNumber(request.barNumber())) {
            throw ApiException.conflict("A lawyer with this bar number already exists");
        }
        apply(lawyer, request);
        if (admin && request.fullName() != null) {
            lawyer.getUser().setFullName(request.fullName());
        }
        if (admin && request.phone() != null) {
            lawyer.getUser().setPhone(request.phone());
        }
        lawyerRepository.save(lawyer);
        auditService.record("LAWYER_UPDATED", "Lawyer", lawyer.getId(),
                "Updated lawyer profile " + lawyer.getUser().getFullName());
        return toResponse(lawyer);
    }

    @Transactional
    public LawyerResponse updateAvailability(Long id, AvailabilityRequest request) {
        Lawyer lawyer = require(id);
        boolean admin = SecurityUtils.hasAnyRole(Role.SUPER_ADMIN, Role.FIRM_ADMIN);
        if (!admin && !id.equals(SecurityUtils.lawyerIdOrNull())) {
            throw ApiException.forbidden("You can only update your own availability");
        }
        lawyer.setAvailability(request.availability());
        lawyerRepository.save(lawyer);
        auditService.record("LAWYER_AVAILABILITY_UPDATED", "Lawyer", lawyer.getId(),
                "Availability set to " + request.availability());
        return toResponse(lawyer);
    }

    @Transactional(readOnly = true)
    public Lawyer require(Long id) {
        return lawyerRepository.findById(id).orElseThrow(() -> ApiException.notFound("Lawyer not found"));
    }

    @Transactional(readOnly = true)
    public Lawyer requireMine() {
        return lawyerRepository.findByUserId(SecurityUtils.currentUserId())
                .orElseThrow(() -> ApiException.notFound("No lawyer profile is linked to this account"));
    }

    private LawyerResponse toResponse(Lawyer lawyer) {
        long active = caseRepository.countByLeadLawyerIdAndStatusNotIn(lawyer.getId(), CLOSED_STATUSES);
        return LawyerResponse.from(lawyer, active);
    }

    private void apply(Lawyer lawyer, LawyerRequest request) {
        lawyer.setBarNumber(request.barNumber());
        lawyer.setSpecializations(request.specializations() == null ? new LinkedHashSet<>()
                : new LinkedHashSet<>(request.specializations()));
        lawyer.setYearsExperience(request.yearsExperience() == null ? 0 : request.yearsExperience());
        lawyer.setHourlyRate(request.hourlyRate() == null ? BigDecimal.ZERO : request.hourlyRate());
        lawyer.setBio(request.bio());
        lawyer.setAvailability(request.availability() == null ? AvailabilityStatus.AVAILABLE
                : request.availability());
        lawyer.setMaxActiveCases(request.maxActiveCases() == null ? 15 : request.maxActiveCases());
        lawyer.setOfficeLocation(request.officeLocation());
        lawyer.setJoinedDate(request.joinedDate() == null ? LocalDate.now() : request.joinedDate());
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
