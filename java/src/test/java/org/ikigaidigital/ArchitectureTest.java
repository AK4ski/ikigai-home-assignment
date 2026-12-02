package org.ikigaidigital;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Test;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAnyPackage;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.type;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

/** Test the dependency rules of the hexagonal layout: everything points inwards, towards the domain. */
class ArchitectureTest {

    private static final String ROOT = "org.ikigaidigital";
    private static final String DOMAIN = "org.ikigaidigital.domain..";
    private static final String APPLICATION = "org.ikigaidigital.application..";
    private static final String ADAPTERS = "org.ikigaidigital.adapter..";
    private static final String INBOUND_ADAPTERS = "org.ikigaidigital.adapter.in..";
    private static final String OUTBOUND_ADAPTERS = "org.ikigaidigital.adapter.out..";
    private static final String CONFIG = "org.ikigaidigital.config..";
    private static final String JDK = "java..";
    private static final String MAIN_CLASS = "TimeDepositApplication";

    private static final JavaClasses CLASSES = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages(ROOT);

    @Test
    void theDomainDependsOnlyOnItselfAndTheJdk() {
        classes().that().resideInAnyPackage(ROOT, DOMAIN).and().doNotHaveSimpleName(MAIN_CLASS)
                .should().onlyDependOnClassesThat().resideInAnyPackage(ROOT, DOMAIN, JDK)
                .check(CLASSES);
    }

    @Test
    void theApplicationLayerDependsOnlyOnTheDomainTheJdkAndTwoSpringAnnotations() {
        classes().that().resideInAPackage(APPLICATION)
                .should().onlyDependOnClassesThat(resideInAnyPackage(ROOT, DOMAIN, APPLICATION, JDK)
                        .or(type(Service.class))
                        .or(type(Transactional.class))
                        .or(type(Isolation.class))
                        .or(type(Propagation.class)))
                .check(CLASSES);
    }

    @Test
    void inboundAdaptersDoNotDependOnOutboundAdapters() {
        noClasses().that().resideInAPackage(INBOUND_ADAPTERS)
                .should().dependOnClassesThat().resideInAPackage(OUTBOUND_ADAPTERS)
                .check(CLASSES);
    }

    @Test
    void outboundAdaptersDoNotDependOnInboundAdapters() {
        noClasses().that().resideInAPackage(OUTBOUND_ADAPTERS)
                .should().dependOnClassesThat().resideInAPackage(INBOUND_ADAPTERS)
                .check(CLASSES);
    }

    @Test
    void onlyAdaptersTheConfigurationAndTheMainClassMayDependOnAdapters() {
        noClasses().that().resideOutsideOfPackages(ADAPTERS, CONFIG).and().doNotHaveSimpleName(MAIN_CLASS)
                .should().dependOnClassesThat().resideInAPackage(ADAPTERS)
                .check(CLASSES);
    }
}
