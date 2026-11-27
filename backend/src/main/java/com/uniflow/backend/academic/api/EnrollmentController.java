package com.uniflow.backend.academic.api;

import com.uniflow.backend.academic.application.EnrollmentService;
import com.uniflow.backend.common.security.SecurityPrincipal;
import com.uniflow.shared.dto.EnrollStudentRequest;
import com.uniflow.shared.dto.EnrollmentResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class EnrollmentController {

    private final EnrollmentService enrollmentService;

    public EnrollmentController(EnrollmentService enrollmentService) {
        this.enrollmentService = enrollmentService;
    }

    @PostMapping("/modules/{moduleId}/enrollments")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public EnrollmentResponse enrollStudent(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @PathVariable UUID moduleId,
            @Valid @RequestBody EnrollStudentRequest request
    ) {
        return enrollmentService.enrollStudent(
                principal.schoolId(),
                moduleId,
                request.studentId(),
                principal.userId(),
                principal.hasRole("ADMIN")
        );
    }

    @GetMapping("/modules/{moduleId}/enrollments")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public List<EnrollmentResponse> listEnrollments(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @PathVariable UUID moduleId
    ) {
        return enrollmentService.listEnrollments(
                principal.schoolId(),
                moduleId,
                principal.userId(),
                principal.hasRole("ADMIN")
        );
    }

    @GetMapping("/students/{studentId}/enrollments")
    @PreAuthorize("hasRole('ADMIN') or #principal.userId().equals(#studentId)")
    public List<EnrollmentResponse> listStudentEnrollments(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @PathVariable UUID studentId
    ) {
        return enrollmentService.listStudentEnrollments(principal.schoolId(), studentId);
    }

    @DeleteMapping("/modules/{moduleId}/enrollments/{studentId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER') or #principal.userId().equals(#studentId)")
    public ResponseEntity<Void> dropEnrollment(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @PathVariable UUID moduleId,
            @PathVariable UUID studentId
    ) {
        enrollmentService.dropEnrollment(
                principal.schoolId(),
                moduleId,
                studentId,
                principal.userId(),
                principal.hasRole("ADMIN")
        );
        return ResponseEntity.noContent().build();
    }
}
