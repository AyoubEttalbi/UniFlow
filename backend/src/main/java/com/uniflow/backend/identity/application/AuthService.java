package com.uniflow.backend.identity.application;

import com.uniflow.backend.common.error.ApiException;
import com.uniflow.backend.common.port.AuditPort;
import com.uniflow.backend.common.security.RequestContext;
import com.uniflow.backend.common.security.SecurityPrincipal;
import com.uniflow.backend.identity.domain.User;
import com.uniflow.backend.identity.domain.UserStatus;
import com.uniflow.backend.identity.infrastructure.UserRepository;
import com.uniflow.shared.dto.LoginRequest;
import com.uniflow.shared.dto.RefreshRequest;
import com.uniflow.shared.dto.TokenResponse;
import com.uniflow.shared.dto.UserSummary;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final TokenService tokenService;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;
    private final AuditPort auditPort;

    public AuthService(
            UserRepository userRepository,
            TokenService tokenService,
            PasswordEncoder passwordEncoder,
            Clock clock,
            AuditPort auditPort
    ) {
        this.userRepository = userRepository;
        this.tokenService = tokenService;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
        this.auditPort = auditPort;
    }

    @Transactional
    public TokenResponse login(LoginRequest request) {
        User user = userRepository.findByEmailIgnoreCase(request.email().trim())
                .orElseThrow(() -> ApiException.unauthorized("INVALID_CREDENTIALS", "Invalid email or password"));

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw ApiException.unauthorized("INVALID_CREDENTIALS", "Invalid email or password");
        }

        if (user.getStatus() != UserStatus.ACTIVE) {
            throw ApiException.unauthorized("ACCOUNT_INACTIVE", "Your account is not active");
        }

        user.setLastLoginAt(clock.instant());
        userRepository.save(user);
        try {
            auditPort.record(user.getSchoolId(), user.getId(), "LOGIN", "USER", user.getId(),
                    RequestContext.clientIp(), RequestContext.userAgent(), null);
        } catch (RuntimeException ignored) {
        }

        return tokenService.createTokens(user);
    }

    public TokenResponse refresh(RefreshRequest request) {
        return tokenService.rotateRefreshToken(request.refreshToken());
    }

    @Transactional
    public void logout(RefreshRequest request) {
        if (request != null && request.refreshToken() != null && !request.refreshToken().isBlank()) {
            tokenService.revokeRefreshToken(request.refreshToken());
        }
    }

    @Transactional(readOnly = true)
    public UserSummary getMe(SecurityPrincipal principal) {
        User user = userRepository.findById(principal.userId())
                .orElseThrow(() -> ApiException.notFound("USER_NOT_FOUND", "User not found"));

        Set<String> roleCodes = user.getRoles().stream()
                .map(r -> r.getCode())
                .collect(Collectors.toSet());

        return new UserSummary(
                user.getId(),
                user.getSchoolId(),
                user.getEmail(),
                user.getFirstName(),
                user.getLastName(),
                roleCodes
        );
    }
}
