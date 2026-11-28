package com.uniflow.backend.activity.api;

import com.uniflow.backend.activity.application.ActivityService;
import com.uniflow.backend.activity.application.PlannerService;
import com.uniflow.backend.activity.domain.ActivityAttachment;
import com.uniflow.backend.common.security.SecurityPrincipal;
import com.uniflow.shared.dto.ActivityRequest;
import com.uniflow.shared.dto.ActivityResponse;
import com.uniflow.shared.dto.AttachmentResponse;
import com.uniflow.shared.dto.PageResponse;
import com.uniflow.shared.dto.UpdateCompletionRequest;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.InvalidMediaTypeException;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class ActivityController {

    private final ActivityService activityService;
    private final PlannerService plannerService;

    public ActivityController(ActivityService activityService, PlannerService plannerService) {
        this.activityService = activityService;
        this.plannerService = plannerService;
    }

    @GetMapping("/activities")
    public PageResponse<ActivityResponse> search(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @RequestParam(required = false) UUID moduleId,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            @RequestParam(required = false, name = "q") String query,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return plannerService.search(principal, moduleId, type, status, from, to, query, page, size);
    }

    @GetMapping("/activities/{activityId}")
    public ActivityResponse getActivity(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @PathVariable UUID activityId
    ) {
        return activityService.getActivity(principal, activityId);
    }

    @PostMapping("/modules/{moduleId}/activities")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public ActivityResponse createActivity(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @PathVariable UUID moduleId,
            @Valid @RequestBody ActivityRequest request
    ) {
        return activityService.createActivity(principal, moduleId, request);
    }

    @PutMapping("/activities/{activityId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public ActivityResponse updateActivity(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @PathVariable UUID activityId,
            @Valid @RequestBody ActivityRequest request
    ) {
        return activityService.updateActivity(principal, activityId, request);
    }

    @DeleteMapping("/activities/{activityId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public ResponseEntity<Void> deleteActivity(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @PathVariable UUID activityId
    ) {
        activityService.deleteActivity(principal, activityId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/activities/{activityId}/publish")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public ActivityResponse publishActivity(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @PathVariable UUID activityId
    ) {
        return activityService.publishActivity(principal, activityId);
    }

    @PostMapping("/activities/{activityId}/close")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public ActivityResponse closeActivity(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @PathVariable UUID activityId
    ) {
        return activityService.closeActivity(principal, activityId);
    }

    @PostMapping("/activities/{activityId}/archive")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public ActivityResponse archiveActivity(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @PathVariable UUID activityId
    ) {
        return activityService.archiveActivity(principal, activityId);
    }

    @PutMapping("/activities/{activityId}/completion")
    @PreAuthorize("hasRole('STUDENT')")
    public ActivityResponse updateCompletion(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @PathVariable UUID activityId,
            @Valid @RequestBody UpdateCompletionRequest request
    ) {
        return activityService.updateCompletion(principal, activityId, request);
    }

    @GetMapping("/activities/{activityId}/attachments")
    public List<AttachmentResponse> listAttachments(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @PathVariable UUID activityId
    ) {
        return activityService.listAttachments(principal, activityId);
    }

    @PostMapping(path = "/activities/{activityId}/attachments", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public AttachmentResponse uploadAttachment(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @PathVariable UUID activityId,
            @RequestParam("file") MultipartFile file
    ) {
        return activityService.uploadAttachment(principal, activityId, file);
    }

    @GetMapping("/activities/{activityId}/attachments/{attachmentId}")
    public ResponseEntity<byte[]> downloadAttachment(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @PathVariable UUID activityId,
            @PathVariable UUID attachmentId
    ) {
        ActivityService.DownloadedAttachment downloaded = activityService.downloadAttachment(
                principal,
                activityId,
                attachmentId
        );
        ActivityAttachment attachment = downloaded.attachment();
        MediaType mediaType;
        try {
            mediaType = MediaType.parseMediaType(attachment.getContentType());
        } catch (InvalidMediaTypeException exception) {
            mediaType = MediaType.APPLICATION_OCTET_STREAM;
        }
        ContentDisposition disposition = ContentDisposition.attachment()
                .filename(attachment.getFileName(), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .contentType(mediaType)
                .contentLength(downloaded.content().length)
                .body(downloaded.content());
    }

    @DeleteMapping("/activities/{activityId}/attachments/{attachmentId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public ResponseEntity<Void> deleteAttachment(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @PathVariable UUID activityId,
            @PathVariable UUID attachmentId
    ) {
        activityService.deleteAttachment(principal, activityId, attachmentId);
        return ResponseEntity.noContent().build();
    }
}
