package com.uniflow.backend.group.api;

import com.uniflow.backend.common.security.SecurityPrincipal;
import com.uniflow.backend.group.application.SubmissionService;
import com.uniflow.shared.dto.EvaluationResponse;
import com.uniflow.shared.dto.ReviewRequest;
import com.uniflow.shared.dto.SubmissionQueueItem;
import com.uniflow.shared.dto.SubmissionResponse;
import com.uniflow.shared.dto.SubmissionVersionResponse;
import jakarta.validation.Valid;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class SubmissionController {

    private final SubmissionService submissionService;

    public SubmissionController(SubmissionService submissionService) {
        this.submissionService = submissionService;
    }

    @PostMapping(path = "/tasks/{taskId}/submissions", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public SubmissionResponse submit(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @PathVariable UUID taskId,
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "notes", required = false) String notes
    ) {
        return submissionService.submit(principal, taskId, file, notes);
    }

    @GetMapping("/projects/{activityId}/submissions")
    public List<SubmissionQueueItem> queue(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @PathVariable UUID activityId
    ) {
        return submissionService.queue(principal, activityId);
    }

    @GetMapping("/tasks/{taskId}/submission")
    public SubmissionResponse getSubmission(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @PathVariable UUID taskId
    ) {
        return submissionService.getSubmission(principal, taskId);
    }

    @PostMapping("/submissions/{submissionId}/review")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public SubmissionResponse review(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @PathVariable UUID submissionId,
            @Valid @RequestBody ReviewRequest request
    ) {
        return submissionService.review(principal, submissionId, request);
    }

    @GetMapping("/submissions/{submissionId}/versions")
    public List<SubmissionVersionResponse> versions(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @PathVariable UUID submissionId
    ) {
        return submissionService.versions(principal, submissionId);
    }

    @GetMapping("/submissions/{submissionId}/history")
    public List<EvaluationResponse> history(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @PathVariable UUID submissionId
    ) {
        return submissionService.history(principal, submissionId);
    }

    @GetMapping("/submissions/{submissionId}/versions/{versionNo}/download")
    public ResponseEntity<byte[]> download(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @PathVariable UUID submissionId,
            @PathVariable int versionNo
    ) {
        SubmissionService.DownloadedVersion downloaded =
                submissionService.download(principal, submissionId, versionNo);
        ContentDisposition disposition = ContentDisposition.attachment()
                .filename(downloaded.fileName(), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .contentType(MediaType.parseMediaType(downloaded.contentType()))
                .contentLength(downloaded.content().length)
                .body(downloaded.content());
    }
}
