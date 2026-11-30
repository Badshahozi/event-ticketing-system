package com.eventtix;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Dependencies point inward: ui and web -> service -> domain; infra -> service/domain. Only App knows everything. */
class ArchitectureTest {
    private static JavaClasses classes;

    @BeforeAll static void load() {
        classes = new ClassFileImporter()
                .withImportOption(new ImportOption.DoNotIncludeTests())
                .importPackages("com.eventtix");
    }

    @Test void domainDependsOnNothingInside() {
        noClasses().that().resideInAPackage("com.eventtix.domain..")
                .should().dependOnClassesThat().resideInAnyPackage("com.eventtix.service..", "com.eventtix.infra..", "com.eventtix.ui..", "com.eventtix.web..", "com.eventtix")
                .check(classes);
    }

    @Test void serviceDoesNotKnowInfraOrInterfaces() {
        noClasses().that().resideInAPackage("com.eventtix.service..")
                .should().dependOnClassesThat().resideInAnyPackage("com.eventtix.infra..", "com.eventtix.ui..", "com.eventtix.web..", "com.eventtix")
                .check(classes);
    }

    @Test void infraDoesNotKnowInterfaces() {
        noClasses().that().resideInAPackage("com.eventtix.infra..")
                .should().dependOnClassesThat().resideInAnyPackage("com.eventtix.ui..", "com.eventtix.web..", "com.eventtix")
                .check(classes);
    }

    @Test void uiDoesNotKnowInfraOrWeb() {
        noClasses().that().resideInAPackage("com.eventtix.ui..")
                .should().dependOnClassesThat().resideInAnyPackage("com.eventtix.infra..", "com.eventtix.web..", "com.eventtix")
                .check(classes);
    }

    @Test void webDoesNotKnowInfraOrConsoleUi() {
        noClasses().that().resideInAPackage("com.eventtix.web..")
                .should().dependOnClassesThat().resideInAnyPackage("com.eventtix.infra..", "com.eventtix.ui..", "com.eventtix")
                .check(classes);
    }

    /** The services must work with any repository, so they may only use the interface, never FileRepository or InMemoryRepository. */
    @Test void servicesUseTheRepositoryInterfaceOnly() {
        noClasses().that().resideInAPackage("com.eventtix.service..")
                .should().dependOnClassesThat().haveSimpleNameEndingWith("FileRepository")
                .orShould().dependOnClassesThat().haveSimpleNameEndingWith("InMemoryRepository")
                .check(classes);
    }
}
