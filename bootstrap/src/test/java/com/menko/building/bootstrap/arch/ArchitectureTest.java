package com.menko.building.bootstrap.arch;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

@AnalyzeClasses(
        packages = "com.menko.building",
        importOptions = {ImportOption.DoNotIncludeTests.class}
)
class ArchitectureTest {

    private static final String DOMAIN         = "com.menko.building.domain..";
    private static final String APPLICATION    = "com.menko.building.application..";
    private static final String INFRASTRUCTURE = "com.menko.building.infrastructure..";
    private static final String PRESENTATION   = "com.menko.building.presentation..";

    // ===== Isolation couche Domaine =====

    @ArchTest
    static final ArchRule domain_ne_depend_pas_application = noClasses()
            .that().resideInAPackage(DOMAIN)
            .should().dependOnClassesThat().resideInAPackage(APPLICATION)
            .because("Le domaine ne doit pas dépendre de la couche application");

    @ArchTest
    static final ArchRule domain_ne_depend_pas_infrastructure = noClasses()
            .that().resideInAPackage(DOMAIN)
            .should().dependOnClassesThat().resideInAPackage(INFRASTRUCTURE)
            .because("Le domaine ne doit pas dépendre de l'infrastructure");

    @ArchTest
    static final ArchRule domain_ne_depend_pas_presentation = noClasses()
            .that().resideInAPackage(DOMAIN)
            .should().dependOnClassesThat().resideInAPackage(PRESENTATION)
            .because("Le domaine ne doit pas dépendre de la présentation");

    // ===== Isolation couche Application =====

    @ArchTest
    static final ArchRule application_ne_depend_pas_infrastructure = noClasses()
            .that().resideInAPackage(APPLICATION)
            .should().dependOnClassesThat().resideInAPackage(INFRASTRUCTURE)
            .because("La couche application ne doit pas dépendre de l'infrastructure");

    @ArchTest
    static final ArchRule application_ne_depend_pas_presentation = noClasses()
            .that().resideInAPackage(APPLICATION)
            .should().dependOnClassesThat().resideInAPackage(PRESENTATION)
            .because("La couche application ne doit pas dépendre de la présentation");

    // ===== Isolation couche Infrastructure =====

    @ArchTest
    static final ArchRule infrastructure_ne_depend_pas_presentation = noClasses()
            .that().resideInAPackage(INFRASTRUCTURE)
            .should().dependOnClassesThat().resideInAPackage(PRESENTATION)
            .because("L'infrastructure ne doit pas dépendre de la présentation");

    // ===== Règles structurelles =====

    @ArchTest
    static final ArchRule controllers_naccedent_pas_entites_jpa = noClasses()
            .that().resideInAPackage("..presentation.rest.controller..")
            .should().dependOnClassesThat().resideInAPackage("..infrastructure.persistence.entity..")
            .because("Les controllers ne doivent pas accéder directement aux entités JPA");

    @ArchTest
    static final ArchRule controllers_naccedent_pas_repositories = noClasses()
            .that().resideInAPackage("..presentation.rest.controller..")
            .should().dependOnClassesThat().resideInAPackage("..infrastructure.persistence.repository..")
            .because("Les controllers ne doivent pas accéder directement aux repositories JPA");

    @ArchTest
    static final ArchRule interfaces_usecase_dans_domain_port_in = classes()
            .that().haveSimpleNameEndingWith("UseCase")
            .and().areInterfaces()
            .should().resideInAPackage("..domain.port.in..")
            .because("Les interfaces UseCase doivent être définies dans domain.port.in");

    @ArchTest
    static final ArchRule interfaces_port_sortant_dans_domain_port_out = classes()
            .that().haveSimpleNameEndingWith("Port")
            .and().areInterfaces()
            .should().resideInAPackage("..domain.port.out..")
            .because("Les interfaces Port sortant doivent être dans domain.port.out");

    @ArchTest
    static final ArchRule implementations_usecase_dans_application = classes()
            .that().haveSimpleNameEndingWith("UseCaseImpl")
            .should().resideInAPackage("..application.usecase..")
            .because("Les implémentations UseCase doivent résider dans application.usecase");
}
