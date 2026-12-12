package com.uniflow.backend.identity.api;

import com.uniflow.backend.common.security.SecurityPrincipal;
import com.uniflow.backend.identity.application.UserAdminService;
import com.uniflow.shared.dto.AdminUserResponse;
import com.uniflow.shared.dto.CreateUserRequest;
import com.uniflow.shared.dto.PageResponse;
import com.uniflow.shared.dto.UpdateUserRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/users")
@PreAuthorize("hasRole('ADMIN')")
public class UserAdminController {

    private final UserAdminService userAdminService;

    public UserAdminController(UserAdminService userAdminService) {
        this.userAdminService = userAdminService;
    }

    @GetMapping
    public PageResponse<AdminUserResponse> list(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @RequestParam(required = false) String role,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return userAdminService.list(principal, role, status, q, page, size);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AdminUserResponse create(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @Valid @RequestBody CreateUserRequest request
    ) {
        return userAdminService.create(principal, request);
    }

    @PatchMapping("/{userId}")
    public AdminUserResponse update(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @PathVariable UUID userId,
            @Valid @RequestBody UpdateUserRequest request
    ) {
        return userAdminService.update(principal, userId, request);
    }
}
