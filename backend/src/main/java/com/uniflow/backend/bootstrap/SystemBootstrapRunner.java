package com.uniflow.backend.bootstrap;

import com.uniflow.backend.academic.application.SchoolService;
import com.uniflow.backend.identity.application.UserBootstrapService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class SystemBootstrapRunner {

    private final SchoolService schoolService;
    private final UserBootstrapService userBootstrapService;

    @Value("${app.bootstrap.admin-email:admin@uniflow.edu}")
    private String adminEmail;

    @Value("${app.bootstrap.admin-password:Admin1234!}")
    private String adminPassword;

    @Value("${app.bootstrap.school-code:DEFAULT}")
    private String schoolCode;

    @Value("${app.bootstrap.school-name:UniFlow Academic Center}")
    private String schoolName;

    public SystemBootstrapRunner(
            SchoolService schoolService,
            UserBootstrapService userBootstrapService
    ) {
        this.schoolService = schoolService;
        this.userBootstrapService = userBootstrapService;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void onApplicationReady() {
        UUID schoolId = schoolService.getOrCreateDefaultSchool(schoolCode, schoolName, "UTC");
        userBootstrapService.bootstrapAdmin(schoolId, adminEmail, adminPassword);
    }
}
