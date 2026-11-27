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
}
