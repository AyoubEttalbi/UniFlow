package com.uniflow.backend.notification.api;

import com.uniflow.backend.common.security.SecurityPrincipal;
import com.uniflow.backend.notification.application.NotificationPreferenceService;
import com.uniflow.shared.dto.NotificationPreferenceRequest;
import com.uniflow.shared.dto.NotificationPreferenceResponse;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/notifications/preferences")
public class NotificationPreferenceController {

    private final NotificationPreferenceService preferenceService;

    public NotificationPreferenceController(NotificationPreferenceService preferenceService) {
        this.preferenceService = preferenceService;
    }

    @GetMapping
    public NotificationPreferenceResponse get(@AuthenticationPrincipal SecurityPrincipal principal) {
        return preferenceService.get(principal);
    }

    @PutMapping
    public NotificationPreferenceResponse update(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @Valid @RequestBody NotificationPreferenceRequest request
    ) {
        return preferenceService.update(principal, request);
    }
}
