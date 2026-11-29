package com.uniflow.backend.bootstrap;

import com.uniflow.backend.academic.application.SchoolService;
import com.uniflow.backend.identity.application.UserBootstrapService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class SystemBootstrapRunner {

    private static final Logger log = LoggerFactory.getLogger(SystemBootstrapRunner.class);

    private final SchoolService schoolService;
    private final UserBootstrapService userBootstrapService;
    private final DemoDataSeeder demoDataSeeder;

    @Value("${app.bootstrap.admin-email}")
    private String adminEmail;

    @Value("${app.bootstrap.admin-password}")
    private String adminPassword;

    @Value("${app.bootstrap.school-code:DEFAULT}")
    private String schoolCode;

    @Value("${app.bootstrap.school-name:UniFlow Academic Center}")
    private String schoolName;

    public SystemBootstrapRunner(
            SchoolService schoolService,
            UserBootstrapService userBootstrapService,
            DemoDataSeeder demoDataSeeder
    ) {
        this.schoolService = schoolService;
        this.userBootstrapService = userBootstrapService;
        this.demoDataSeeder = demoDataSeeder;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void onApplicationReady() {
        UUID schoolId = schoolService.getOrCreateDefaultSchool(schoolCode, schoolName, "UTC");
        UUID adminId = userBootstrapService.bootstrapAdmin(schoolId, adminEmail, adminPassword);
        try {
            demoDataSeeder.seed(schoolId, adminId);
        } catch (RuntimeException exception) {
            log.warn("Demo data seeding failed; application continues without demo data", exception);
        }
    }
}
