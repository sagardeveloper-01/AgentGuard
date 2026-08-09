package com.agentguard.identity.service;

import com.agentguard.audit.service.AuditLedgerService;
import com.agentguard.identity.domain.UserEntity;
import com.agentguard.identity.dto.AuthResponse;
import com.agentguard.identity.dto.LoginUserRequest;
import com.agentguard.identity.dto.RegisterUserRequest;
import com.agentguard.identity.repository.UserRepository;
import com.agentguard.security.jwt.JwtTokenProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final AuditLedgerService auditLedgerService;

    public AuthService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       JwtTokenProvider jwtTokenProvider,
                       AuditLedgerService auditLedgerService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
        this.auditLedgerService = auditLedgerService;
    }

    @Transactional
    public AuthResponse registerUser(RegisterUserRequest request) {
        if (userRepository.findByEmail(request.email()).isPresent()) {
            throw new IllegalArgumentException("User with email '" + request.email() + "' already exists.");
        }

        String userId = "usr_" + UUID.randomUUID().toString().replace("-", "");
        String role = request.role() != null ? request.role() : "ROLE_USER";
        if (!role.startsWith("ROLE_")) {
            role = "ROLE_" + role;
        }

        UserEntity user = UserEntity.builder()
                .userId(userId)
                .email(request.email())
                .passwordHash(passwordEncoder.encode(request.password()))
                .fullName(request.fullName())
                .role(role)
                .status("ACTIVE")
                .build();

        userRepository.save(user);
        log.info("Registered user principal: {} ({})", user.getEmail(), user.getUserId());

        auditLedgerService.recordAuditEntry(
                "system", user.getUserId(), "system_auth",
                "USER_REGISTER", "REGISTER", "ALLOW", 0.0, Map.of("email", user.getEmail()));

        String token = jwtTokenProvider.generateUserToken(user.getUserId(), user.getEmail(), user.getRole());
        return AuthResponse.bearer(token, user.getUserId(), user.getEmail(), user.getRole());
    }

    @Transactional
    public AuthResponse loginUser(LoginUserRequest request) {
        Optional<UserEntity> userOpt = userRepository.findByEmail(request.email());

        if (userOpt.isEmpty() || !passwordEncoder.matches(request.password(), userOpt.get().getPasswordHash())) {
            log.warn("Failed login attempt for email: {}", request.email());
            auditLedgerService.recordAuditEntry(
                    "system", "unknown", "system_auth",
                    "USER_LOGIN_FAILED", "LOGIN", "DENY", 0.8, Map.of("email", request.email()));
            throw new BadCredentialsException("Invalid email or password.");
        }

        UserEntity user = userOpt.get();
        if (!"ACTIVE".equalsIgnoreCase(user.getStatus())) {
            log.warn("Login attempt for inactive user account: {}", user.getEmail());
            throw new BadCredentialsException("User account is inactive or revoked.");
        }

        log.info("Successful login for user: {}", user.getEmail());
        auditLedgerService.recordAuditEntry(
                "system", user.getUserId(), "system_auth",
                "USER_LOGIN_SUCCESS", "LOGIN", "ALLOW", 0.0, Map.of("email", user.getEmail()));

        String token = jwtTokenProvider.generateUserToken(user.getUserId(), user.getEmail(), user.getRole());
        return AuthResponse.bearer(token, user.getUserId(), user.getEmail(), user.getRole());
    }
}
