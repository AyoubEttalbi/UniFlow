package com.uniflow.backend.notification.api;

import com.uniflow.backend.common.security.SecurityPrincipal;
import com.uniflow.backend.notification.application.NotificationService;
import com.uniflow.shared.dto.NotificationResponse;
import com.uniflow.shared.dto.PageResponse;
import com.uniflow.shared.dto.UnreadCountResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    public PageResponse<NotificationResponse> list(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @RequestParam(defaultValue = "false") boolean unreadOnly,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return notificationService.list(principal, unreadOnly, page, size);
    }

    @GetMapping("/unread-count")
    public UnreadCountResponse unreadCount(@AuthenticationPrincipal SecurityPrincipal principal) {
        return notificationService.unreadCount(principal);
    }

    @PostMapping("/{notificationId}/read")
    public ResponseEntity<Void> markRead(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @PathVariable UUID notificationId
    ) {
        notificationService.markRead(principal, notificationId);
        return ResponseEntity.noContent().build();
    }
}
