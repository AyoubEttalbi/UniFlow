package com.uniflow.backend;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

class ArchitectureTest {

    private static final JavaClasses CLASSES = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages("com.uniflow");

    @Test
    void sharedContractsMustNotDependOnSpringJpaOrJavaFx() {
        noClasses()
                .that().resideInAPackage("com.uniflow.shared..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "org.springframework..",
                        "jakarta.persistence..",
                        "javafx..",
                        "com.uniflow.backend..",
                        "com.uniflow.desktop..")
                .check(CLASSES);
    }

    @Test
    void controllersMustNotDependOnRepositoriesOrInfrastructure() {
        noClasses()
                .that().resideInAPackage("..api..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "..infrastructure..",
                        "org.springframework.data.jpa..")
                .allowEmptyShould(true)
                .check(CLASSES);
    }

    @Test
    void commonMustNotDependOnDomainPackages() {
        noClasses()
                .that().resideInAPackage("com.uniflow.backend.common..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "com.uniflow.backend.audit..",
                        "com.uniflow.backend.identity..",
                        "com.uniflow.backend.academic..",
                        "com.uniflow.backend.activity..",
                        "com.uniflow.backend.group..",
                        "com.uniflow.backend.evaluation..",
                        "com.uniflow.backend.notification..",
                        "com.uniflow.backend.resource..",
                        "com.uniflow.backend.exam..")
                .check(CLASSES);
    }

    @Test
    void examMustNotDependOnResourceInternals() {
        noClasses()
                .that().resideInAPackage("com.uniflow.backend.exam..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "com.uniflow.backend.resource.infrastructure..",
                        "com.uniflow.backend.resource.domain..")
                .check(CLASSES);
    }

    @Test
    void resourceMustNotDependOnExam() {
        noClasses()
                .that().resideInAPackage("com.uniflow.backend.resource..")
                .should().dependOnClassesThat().resideInAPackage("com.uniflow.backend.exam..")
                .check(CLASSES);
    }

    @Test
    void examAndResourceMustNotDependOnDomainInternalsOfOtherDomains() {
        noClasses()
                .that().resideInAnyPackage("com.uniflow.backend.exam..", "com.uniflow.backend.resource..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "com.uniflow.backend.academic.infrastructure..",
                        "com.uniflow.backend.academic.domain..",
                        "com.uniflow.backend.identity.infrastructure..",
                        "com.uniflow.backend.identity.domain..")
                .check(CLASSES);
    }

    @Test
    void groupMustNotDependOnActivityInfrastructureOrDomain() {
        noClasses()
                .that().resideInAPackage("com.uniflow.backend.group..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "com.uniflow.backend.activity.infrastructure..",
                        "com.uniflow.backend.activity.domain..")
                .check(CLASSES);
    }

    @Test
    void activityMustNotDependOnGroup() {
        noClasses()
                .that().resideInAPackage("com.uniflow.backend.activity..")
                .should().dependOnClassesThat().resideInAPackage("com.uniflow.backend.group..")
                .check(CLASSES);
    }

    @Test
    void activityMustNotDependOnEvaluation() {
        noClasses()
                .that().resideInAPackage("com.uniflow.backend.activity..")
                .should().dependOnClassesThat().resideInAPackage("com.uniflow.backend.evaluation..")
                .check(CLASSES);
    }

    @Test
    void activityMustNotDependOnAcademicOrIdentityInfrastructureOrEntities() {
        noClasses()
                .that().resideInAPackage("com.uniflow.backend.activity..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "com.uniflow.backend.academic.infrastructure..",
                        "com.uniflow.backend.academic.domain..",
                        "com.uniflow.backend.identity.infrastructure..",
                        "com.uniflow.backend.identity.domain..")
                .check(CLASSES);
    }

    @Test
    void notificationMustNotDependOnActivity() {
        noClasses()
                .that().resideInAPackage("com.uniflow.backend.notification..")
                .should().dependOnClassesThat().resideInAPackage("com.uniflow.backend.activity..")
                .check(CLASSES);
    }

    @Test
    void activityMustNotDependOnNotification() {
        noClasses()
                .that().resideInAPackage("com.uniflow.backend.activity..")
                .should().dependOnClassesThat().resideInAPackage("com.uniflow.backend.notification..")
                .check(CLASSES);
    }

    @Test
    void academicAndIdentityMustNotDependOnActivityOrNotification() {
        noClasses()
                .that().resideInAnyPackage(
                        "com.uniflow.backend.academic..",
                        "com.uniflow.backend.identity..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "com.uniflow.backend.activity..",
                        "com.uniflow.backend.group..",
                        "com.uniflow.backend.evaluation..",
                        "com.uniflow.backend.notification..")
                .check(CLASSES);
    }

    @Test
    void identityMustNotDependOnAcademic() {
        noClasses()
                .that().resideInAPackage("com.uniflow.backend.identity..")
                .should().dependOnClassesThat().resideInAPackage("com.uniflow.backend.academic..")
                .check(CLASSES);
    }

    @Test
    void academicMustNotAccessIdentityInfrastructureOrEntities() {
        noClasses()
                .that().resideInAPackage("com.uniflow.backend.academic..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "com.uniflow.backend.identity.infrastructure..",
                        "com.uniflow.backend.identity.domain..")
                .check(CLASSES);
    }
    @Test
    void groupMustNotDependOnOtherDomainsInternals() {
        noClasses()
                .that().resideInAPackage("com.uniflow.backend.group..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "com.uniflow.backend.identity.infrastructure..",
                        "com.uniflow.backend.identity.domain..",
                        "com.uniflow.backend.academic.infrastructure..",
                        "com.uniflow.backend.academic.domain..",
                        "com.uniflow.backend.notification..")
                .check(CLASSES);
    }

    @Test
    void auditMustNotDependOnOtherDomainInternals() {
        noClasses()
                .that().resideInAPackage("com.uniflow.backend.audit..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "com.uniflow.backend.identity.infrastructure..",
                        "com.uniflow.backend.identity.domain..",
                        "com.uniflow.backend.academic.infrastructure..",
                        "com.uniflow.backend.academic.domain..",
                        "com.uniflow.backend.activity..",
                        "com.uniflow.backend.group..",
                        "com.uniflow.backend.evaluation..",
                        "com.uniflow.backend.notification..")
                .check(CLASSES);
    }

    @Test
    void controllersMustNotDependOnDomainEntities() {
        noClasses()
                .that().resideInAPackage("..api..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "..domain..")
                .allowEmptyShould(true)
                .check(CLASSES);
    }

    @Test
    void evaluationMustNotDependOnGroupInternals() {
        noClasses()
                .that().resideInAPackage("com.uniflow.backend.evaluation..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "com.uniflow.backend.group.infrastructure..",
                        "com.uniflow.backend.group.domain..")
                .check(CLASSES);
    }

    @Test
    void groupMustNotDependOnEvaluation() {
        noClasses()
                .that().resideInAPackage("com.uniflow.backend.group..")
                .should().dependOnClassesThat().resideInAPackage("com.uniflow.backend.evaluation..")
                .check(CLASSES);
    }

    @Test
    void notificationMustNotDependOnGroupOrEvaluation() {
        noClasses()
                .that().resideInAPackage("com.uniflow.backend.notification..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "com.uniflow.backend.group..",
                        "com.uniflow.backend.evaluation..")
                .check(CLASSES);
    }

}
