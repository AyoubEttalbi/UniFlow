package com.uniflow.backend.identity.application;

import com.uniflow.backend.common.error.ApiException;
import com.uniflow.backend.common.port.AuditPort;
import com.uniflow.backend.common.security.RequestContext;
import com.uniflow.backend.common.security.SecurityPrincipal;
import com.uniflow.backend.identity.domain.Role;
import com.uniflow.backend.identity.domain.User;
import com.uniflow.backend.identity.domain.UserStatus;
import com.uniflow.backend.identity.infrastructure.RefreshTokenRepository;
import com.uniflow.backend.identity.infrastructure.RoleRepository;
import com.uniflow.backend.identity.infrastructure.UserRepository;
import com.uniflow.shared.dto.AdminUserResponse;
import com.uniflow.shared.dto.CreateUserRequest;
import com.uniflow.shared.dto.PageResponse;
import com.uniflow.shared.dto.UpdateUserRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/** School-scoped user management for administrators. */
@Service
public class UserAdminService {

    private static final Set<String> ROLES = Set.of("STUDENT", "TEACHER", "ADMIN");

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditPort auditPort;
    private final Clock clock;

    public UserAdminService(UserRepository userRepository, RoleRepository roleRepository,
                            RefreshTokenRepository refreshTokenRepository, PasswordEncoder passwordEncoder,
                            AuditPort auditPort, Clock clock) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditPort = auditPort;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public PageResponse<AdminUserResponse> list(SecurityPrincipal principal, String role, String status,
                                                String query, int page, int size) {
        requireAdmin(principal);
        String roleFilter = role == null || role.isBlank() ? "" : role.trim().toUpperCase(Locale.ROOT);
        if (!roleFilter.isEmpty() && !ROLES.contains(roleFilter)) {
            throw ApiException.badRequest("INVALID_ROLE", "role must be STUDENT, TEACHER or ADMIN");
        }
        Set<UserStatus> statuses = status == null || status.isBlank()
                ? EnumSet.allOf(UserStatus.class)
                : EnumSet.of(parseStatus(status));
        String pattern = query == null || query.isBlank()
                ? "%"
                : "%" + query.trim().toLowerCase(Locale.ROOT).replace("\\", "").replace("%", "").replace("_", "") + "%";
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        Page<User> users = userRepository.search(principal.schoolId(), roleFilter, statuses, pattern,
                PageRequest.of(safePage, safeSize));
        List<AdminUserResponse> content = users.getContent().stream().map(UserAdminService::toResponse).toList();
        return new PageResponse<>(content, users.getNumber(), users.getSize(),
                users.getTotalElements(), users.getTotalPages());
    }

    @Transactional
    public AdminUserResponse create(SecurityPrincipal principal, CreateUserRequest request) {
        requireAdmin(principal);
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw ApiException.conflict("EMAIL_ALREADY_USED", "A user with this email already exists");
        }
        Role role = roleRepository.findByCode(request.role())
                .orElseThrow(() -> ApiException.badRequest("INVALID_ROLE", "Unknown role " + request.role()));
        User user = new User(principal.schoolId(), email, passwordEncoder.encode(request.password()),
                request.firstName().trim(), request.lastName().trim());
        user.addRole(role);
        User saved = userRepository.save(user);
        audit(principal, "USER_CREATED", saved.getId(), "{\"role\":\"" + role.getCode() + "\"}");
        return toResponse(saved);
    }

    @Transactional
    public AdminUserResponse update(SecurityPrincipal principal, UUID userId, UpdateUserRequest request) {
        requireAdmin(principal);
        boolean changeStatus = request.status() != null && !request.status().isBlank();
        boolean resetPassword = request.password() != null && !request.password().isBlank();
        if (!changeStatus && !resetPassword) {
            throw ApiException.badRequest("NOTHING_TO_UPDATE", "Provide a status or a new password");
        }
        User user = userRepository.findById(userId)
                .filter(candidate -> candidate.getSchoolId().equals(principal.schoolId()))
                .orElseThrow(() -> ApiException.notFound("USER_NOT_FOUND", "User not found"));
        Instant now = clock.instant();

        if (changeStatus) {
            UserStatus next = parseStatus(request.status());
            if (next != UserStatus.ACTIVE && user.getId().equals(principal.userId())) {
                throw ApiException.badRequest("CANNOT_DISABLE_SELF", "You cannot disable your own account");
            }
            if (next != user.getStatus()) {
                user.setStatus(next);
                if (next != UserStatus.ACTIVE) {
                    refreshTokenRepository.revokeAllForUser(user.getId(), now);
                }
                audit(principal, "USER_STATUS_CHANGED", user.getId(), "{\"status\":\"" + next + "\"}");
            }
        }
        if (resetPassword) {
            user.setPasswordHash(passwordEncoder.encode(request.password()));
            refreshTokenRepository.revokeAllForUser(user.getId(), now);
            audit(principal, "USER_PASSWORD_RESET", user.getId(), null);
        }
        user.setUpdatedAt(now);
        return toResponse(userRepository.save(user));
    }

    private void audit(SecurityPrincipal principal, String action, UUID userId, String metadata) {
        auditPort.record(principal.schoolId(), principal.userId(), action, "USER", userId,
                RequestContext.clientIp(), RequestContext.userAgent(), metadata);
    }

    private static void requireAdmin(SecurityPrincipal principal) {
        if (principal == null || !principal.hasRole("ADMIN")) {
            throw ApiException.forbidden("ACCESS_DENIED", "Only administrators can manage users");
        }
    }

    private static UserStatus parseStatus(String status) {
        try {
            return UserStatus.valueOf(status.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw ApiException.badRequest("INVALID_STATUS", "status must be ACTIVE, INACTIVE or SUSPENDED");
        }
    }

    private static AdminUserResponse toResponse(User user) {
        return new AdminUserResponse(user.getId(), user.getEmail(), user.getFirstName(), user.getLastName(),
                user.getRoles().stream().map(Role::getCode).collect(Collectors.toSet()),
                user.getStatus().name(), user.getLastLoginAt(), user.getCreatedAt());
    }
}
