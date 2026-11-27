package com.uniflow.backend.academic.api;

import com.uniflow.backend.academic.application.AcademicStructureService;
import com.uniflow.backend.common.security.SecurityPrincipal;
import com.uniflow.shared.dto.AcademicYearResponse;
import com.uniflow.shared.dto.CreateAcademicYearRequest;
import com.uniflow.shared.dto.CreateSemesterRequest;
import com.uniflow.shared.dto.SemesterResponse;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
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
public class AcademicStructureController {

    private final AcademicStructureService structureService;

    public AcademicStructureController(AcademicStructureService structureService) {
        this.structureService = structureService;
    }

    @PostMapping("/academic-years")
    @PreAuthorize("hasRole('ADMIN')")
    public AcademicYearResponse createAcademicYear(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @Valid @RequestBody CreateAcademicYearRequest request
    ) {
        return structureService.createAcademicYear(principal.schoolId(), request);
    }

    @GetMapping("/academic-years")
    public List<AcademicYearResponse> listAcademicYears(
            @AuthenticationPrincipal SecurityPrincipal principal
    ) {
        return structureService.listAcademicYears(principal.schoolId());
    }

    @PostMapping("/academic-years/{yearId}/semesters")
    @PreAuthorize("hasRole('ADMIN')")
    public SemesterResponse createSemester(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @PathVariable UUID yearId,
            @Valid @RequestBody CreateSemesterRequest request
    ) {
        return structureService.createSemester(principal.schoolId(), yearId, request);
    }

    @GetMapping("/academic-years/{yearId}/semesters")
    public List<SemesterResponse> listSemesters(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @PathVariable UUID yearId
    ) {
        return structureService.listSemesters(principal.schoolId(), yearId);
    }
}
