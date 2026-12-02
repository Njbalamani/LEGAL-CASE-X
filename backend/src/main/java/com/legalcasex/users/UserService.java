package com.legalcasex.users;

import com.legalcasex.audit.AuditService;
import com.legalcasex.clients.repository.ClientRepository;
import com.legalcasex.common.ApiException;
import com.legalcasex.common.PageResponse;
import com.legalcasex.common.enums.Enums.Role;
import com.legalcasex.lawyers.repository.LawyerRepository;
import com.legalcasex.security.SecurityUtils;
import com.legalcasex.users.dto.UserDtos.ResetPasswordRequest;
import com.legalcasex.users.dto.UserDtos.UserCreateRequest;
import com.legalcasex.users.dto.UserDtos.UserResponse;
import com.legalcasex.users.dto.UserDtos.UserUpdateRequest;
import com.legalcasex.users.entity.User;
import com.legalcasex.users.repository.UserRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final ClientRepository clientRepository;
    private final LawyerRepository lawyerRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;

    public UserService(UserRepository userRepository,
                       ClientRepository clientRepository,
                       LawyerRepository lawyerRepository,
                       PasswordEncoder passwordEncoder,
                       AuditService auditService) {
        this.userRepository = userRepository;
        this.clientRepository = clientRepository;
        this.lawyerRepository = lawyerRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public PageResponse<UserResponse> list(String keyword, Role role, int page, int size) {
        var result = userRepository.search(blankToNull(keyword), role,
                PageRequest.of(page, Math.min(size, 100), Sort.by("fullName").ascending()));
        return PageResponse.from(result, this::toResponse);
    }

    @Transactional(readOnly = true)
    public UserResponse get(Long id) {
        return toResponse(require(id));
    }

    @Transactional
    public UserResponse create(UserCreateRequest request) {
        if (request.role() == Role.CLIENT) {
            throw ApiException.badRequest("Client accounts must use the client registration flow");
        }
        authorizeRoleAssignment(request.role());
        if (userRepository.existsByEmailIgnoreCase(request.email())) {
            throw ApiException.conflict("A user with this email already exists");
        }
        User user = new User();
        user.setFullName(request.fullName());
        user.setEmail(request.email().toLowerCase());
        user.setPhone(request.phone());
        user.setDesignation(request.designation());
        user.setRole(request.role());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setEnabled(true);
        userRepository.save(user);
        auditService.record("USER_CREATED", "User", user.getId(),
                "Created " + user.getRole() + " account for " + user.getEmail());
        return toResponse(user);
    }

    @Transactional
    public UserResponse update(Long id, UserUpdateRequest request) {
        User user = require(id);
        if (user.getRole() == Role.SUPER_ADMIN && !SecurityUtils.hasAnyRole(Role.SUPER_ADMIN)) {
            throw ApiException.forbidden("Only a super admin can modify a super admin account");
        }
        authorizeRoleAssignment(request.role());
        if (user.getId().equals(SecurityUtils.currentUserId()) && !request.enabled()) {
            throw ApiException.badRequest("You cannot disable your own account");
        }
        user.setFullName(request.fullName());
        user.setPhone(request.phone());
        user.setDesignation(request.designation());
        user.setRole(request.role());
        user.setEnabled(request.enabled());
        userRepository.save(user);
        auditService.record("USER_UPDATED", "User", user.getId(), "Updated user " + user.getEmail());
        return toResponse(user);
    }

    @Transactional
    public void resetPassword(Long id, ResetPasswordRequest request) {
        User user = require(id);
        if (user.getRole() == Role.SUPER_ADMIN && !SecurityUtils.hasAnyRole(Role.SUPER_ADMIN)) {
            throw ApiException.forbidden("Only a super admin can reset a super admin password");
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);
        auditService.record("USER_PASSWORD_RESET", "User", user.getId(),
                "Administrator reset password for " + user.getEmail());
    }

    private void authorizeRoleAssignment(Role role) {
        if (role == Role.SUPER_ADMIN && !SecurityUtils.hasAnyRole(Role.SUPER_ADMIN)) {
            throw ApiException.forbidden("Only a super admin can assign the super admin role");
        }
    }

    private User require(Long id) {
        return userRepository.findById(id).orElseThrow(() -> ApiException.notFound("User not found"));
    }

    private UserResponse toResponse(User user) {
        Long clientId = clientRepository.findByUserId(user.getId()).map(c -> c.getId()).orElse(null);
        Long lawyerId = lawyerRepository.findByUserId(user.getId()).map(l -> l.getId()).orElse(null);
        return UserResponse.from(user, clientId, lawyerId);
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
