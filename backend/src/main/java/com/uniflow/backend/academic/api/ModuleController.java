package com.uniflow.backend.academic.api;

import com.uniflow.backend.academic.application.ModuleService;
import com.uniflow.backend.common.security.SecurityPrincipal;
import com.uniflow.shared.dto.CreateModuleRequest;
import com.uniflow.shared.dto.ModuleResponse;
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
public class ModuleController {

    private final ModuleService moduleService;

    public ModuleController(ModuleService moduleService) {
        this.moduleService = moduleService;
    }

    @PostMapping("/semesters/{semesterId}/modules")
    @PreAuthorize("hasRole('ADMIN') or (hasRole('TEACHER') and #principal.userId().equals(#request.teacherId()))")
    public ModuleResponse createModule(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @PathVariable UUID semesterId,
            @Valid @RequestBody CreateModuleRequest request
    ) {
        return moduleService.createModule(principal.schoolId(), semesterId, request);
    }

    @GetMapping("/semesters/{semesterId}/modules")
    public List<ModuleResponse> listBySemester(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @PathVariable UUID semesterId
    ) {
        return moduleService.listModulesBySemester(principal.schoolId(), semesterId);
    }

    @GetMapping("/modules/{moduleId}")
    public ModuleResponse getModule(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @PathVariable UUID moduleId
    ) {
        return moduleService.getModule(principal.schoolId(), moduleId);
    }

    @GetMapping("/teachers/{teacherId}/modules")
    @PreAuthorize("hasRole('ADMIN') or #principal.userId().equals(#teacherId)")
    public List<ModuleResponse> listForTeacher(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @PathVariable UUID teacherId
    ) {
        return moduleService.listModulesForTeacher(principal.schoolId(), teacherId);
    }
}
