package com.uniflow.backend.activity.api;

import com.uniflow.backend.activity.application.PlannerService;
import com.uniflow.backend.activity.application.StudySchedulerService;
import com.uniflow.backend.common.security.SecurityPrincipal;
import com.uniflow.shared.dto.CalendarEvent;
import com.uniflow.shared.dto.PlannerDashboardResponse;
import com.uniflow.shared.dto.PlannerModule;
import com.uniflow.shared.dto.StudyPlanResponse;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/planner")
public class PlannerController {

    private final PlannerService plannerService;
    private final StudySchedulerService studySchedulerService;

    public PlannerController(PlannerService plannerService, StudySchedulerService studySchedulerService) {
        this.plannerService = plannerService;
        this.studySchedulerService = studySchedulerService;
    }

    @GetMapping("/dashboard")
    public PlannerDashboardResponse dashboard(@AuthenticationPrincipal SecurityPrincipal principal) {
        return plannerService.dashboard(principal);
    }

    @GetMapping("/modules")
    public List<PlannerModule> modules(@AuthenticationPrincipal SecurityPrincipal principal) {
        return plannerService.myModules(principal);
    }

    @GetMapping("/schedule")
    public StudyPlanResponse schedule(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @RequestParam(defaultValue = "4") BigDecimal hoursPerDay,
            @RequestParam(defaultValue = "7") int days,
            @RequestParam(required = false) UUID moduleId
    ) {
        return studySchedulerService.plan(principal, hoursPerDay, days, moduleId);
    }

    @GetMapping("/calendar")
    public List<CalendarEvent> calendar(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            @RequestParam(required = false) UUID moduleId
    ) {
        return plannerService.calendar(principal, from, to, moduleId);
    }

    @GetMapping(value = "/calendar.ics", produces = "text/calendar")
    public ResponseEntity<String> exportCalendar(
            @AuthenticationPrincipal SecurityPrincipal principal,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            @RequestParam(required = false) UUID moduleId
    ) {
        String calendar = plannerService.exportIcs(principal, from, to, moduleId);
        ContentDisposition disposition = ContentDisposition.attachment()
                .filename("uniflow-calendar.ics")
                .build();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .contentType(MediaType.parseMediaType("text/calendar;charset=UTF-8"))
                .body(calendar);
    }
}
