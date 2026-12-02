package com.legalcasex.auth;

import com.legalcasex.audit.AuditService;
import com.legalcasex.auth.dto.AuthDtos.ChangePasswordRequest;
import com.legalcasex.auth.dto.AuthDtos.LoginRequest;
import com.legalcasex.auth.dto.AuthDtos.LoginResponse;
import com.legalcasex.auth.dto.AuthDtos.RegisterRequest;
import com.legalcasex.auth.dto.AuthDtos.UserView;
import com.legalcasex.clients.entity.Client;
import com.legalcasex.clients.repository.ClientRepository;
import com.legalcasex.common.ApiException;
import com.legalcasex.common.enums.Enums.ClientStatus;
import com.legalcasex.common.enums.Enums.Role;
import com.legalcasex.security.AppUserPrincipal;
import com.legalcasex.security.CustomUserDetailsService;
import com.legalcasex.security.JwtService;
import com.legalcasex.security.SecurityUtils;
import com.legalcasex.users.entity.User;
import com.legalcasex.users.repository.UserRepository;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final CustomUserDetailsService userDetailsService;
    private final JwtService jwtService;
    private final UserRepository userRepository;
    private final ClientRepository clientRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;

    public AuthService(AuthenticationManager authenticationManager,
                       CustomUserDetailsService userDetailsService,
                       JwtService jwtService,
                       UserRepository userRepository,
                       ClientRepository clientRepository,
                       PasswordEncoder passwordEncoder,
                       AuditService auditService) {
        this.authenticationManager = authenticationManager;
        this.userDetailsService = userDetailsService;
        this.jwtService = jwtService;
        this.userRepository = userRepository;
        this.clientRepository = clientRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditService = auditService;
    }

    @Transactional
    public LoginResponse login(LoginRequest request, String ipAddress, String userAgent) {
        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.email().toLowerCase(), request.password()));
        } catch (BadCredentialsException ex) {
            auditService.recordLogin(request.email(), false, ipAddress, userAgent, "Invalid credentials");
            throw ex;
        }
        AppUserPrincipal principal = (AppUserPrincipal) userDetailsService.loadUserByUsername(request.email());
        User user = userRepository.findById(principal.getId())
                .orElseThrow(() -> ApiException.notFound("User not found"));
        user.setLastLoginAt(Instant.now());
        userRepository.save(user);
        auditService.recordLogin(user.getEmail(), true, ipAddress, userAgent, null);
        auditService.record("LOGIN", "User", user.getId(), "Successful login");
        String token = jwtService.generateToken(principal);
        return new LoginResponse(token, "Bearer", jwtService.getTtlSeconds(), toView(user, principal));
    }

    @Transactional
    public LoginResponse register(RegisterRequest request, String ipAddress, String userAgent) {
        String email = request.email().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw ApiException.conflict("An account with this email already exists");
        }
        User user = new User();
        user.setFullName(request.fullName());
        user.setEmail(email);
        user.setPhone(request.phone());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(Role.CLIENT);
        user.setDesignation("Client");
        user.setEnabled(true);
        userRepository.save(user);

        Client client = new Client();
        client.setClientCode(nextClientCode());
        client.setType(request.clientType());
        client.setStatus(ClientStatus.ACTIVE);
        boolean corporate = request.clientType() == com.legalcasex.common.enums.Enums.ClientType.CORPORATE;
        client.setName(corporate && request.organizationName() != null && !request.organizationName().isBlank()
                ? request.organizationName() : request.fullName());
        client.setContactPerson(corporate ? request.fullName() : null);
        client.setEmail(email);
        client.setPhone(request.phone());
        client.setUser(user);
        client.setOnboardedDate(LocalDate.now());
        client.setCreatedBy(user);
        clientRepository.save(client);

        auditService.record("CLIENT_SELF_REGISTERED", "Client", client.getId(),
                "Self-service registration for " + client.getName());
        AppUserPrincipal principal = (AppUserPrincipal) userDetailsService.loadUserByUsername(email);
        auditService.recordLogin(email, true, ipAddress, userAgent, "Registration auto-login");
        String token = jwtService.generateToken(principal);
        return new LoginResponse(token, "Bearer", jwtService.getTtlSeconds(), toView(user, principal));
    }

    @Transactional(readOnly = true)
    public UserView me() {
        AppUserPrincipal principal = SecurityUtils.currentUser();
        User user = userRepository.findById(principal.getId())
                .orElseThrow(() -> ApiException.notFound("User not found"));
        return toView(user, principal);
    }

    @Transactional
    public void changePassword(ChangePasswordRequest request) {
        AppUserPrincipal principal = SecurityUtils.currentUser();
        User user = userRepository.findById(principal.getId())
                .orElseThrow(() -> ApiException.notFound("User not found"));
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw ApiException.badRequest("Current password is incorrect");
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);
        auditService.record("PASSWORD_CHANGED", "User", user.getId(), "User changed password");
    }

    private UserView toView(User user, AppUserPrincipal principal) {
        return new UserView(user.getId(), user.getEmail(), user.getFullName(), user.getRole(),
                user.getPhone(), user.getDesignation(), principal.getClientId(), principal.getLawyerId());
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
}
