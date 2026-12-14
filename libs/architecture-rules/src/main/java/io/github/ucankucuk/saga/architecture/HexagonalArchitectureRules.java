package io.github.ucankucuk.saga.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;

import com.tngtech.archunit.lang.ArchRule;

/**
 * ArchUnit rules for the hexagonal (ports and adapters) layout used by every service.
 *
 * <p>Expected packages below the service base package:
 *
 * <ul>
 *   <li>{@code domain} - aggregates, value objects, domain events; no framework code
 *   <li>{@code application} - use cases and ports (interfaces) the domain needs
 *   <li>{@code adapter} - inbound (REST, job workers, consumers) and outbound (JPA, Kafka) adapters
 *   <li>{@code config} - Spring wiring
 * </ul>
 */
public final class HexagonalArchitectureRules {

    private static final String DOMAIN = "Domain";
    private static final String APPLICATION = "Application";
    private static final String ADAPTER = "Adapter";
    private static final String CONFIG = "Config";

    private HexagonalArchitectureRules() {}

    /** Dependencies may only point inwards: adapter -> application -> domain. */
    public static ArchRule layersDependInwards(String basePackage) {
        return layeredArchitecture()
                .consideringOnlyDependenciesInLayers()
                .withOptionalLayers(true)
                .layer(DOMAIN)
                .definedBy(basePackage + ".domain..")
                .layer(APPLICATION)
                .definedBy(basePackage + ".application..")
                .layer(ADAPTER)
                .definedBy(basePackage + ".adapter..")
                .layer(CONFIG)
                .definedBy(basePackage + ".config..")
                .whereLayer(ADAPTER)
                .mayOnlyBeAccessedByLayers(CONFIG)
                .whereLayer(APPLICATION)
                .mayOnlyBeAccessedByLayers(ADAPTER, CONFIG)
                .whereLayer(DOMAIN)
                .mayOnlyBeAccessedByLayers(APPLICATION, ADAPTER, CONFIG);
    }

    /** The domain model is plain Java: no Spring, JPA, Jackson or Camunda types. */
    public static ArchRule domainIsFrameworkFree(String basePackage) {
        return noClasses()
                .that()
                .resideInAPackage(basePackage + ".domain..")
                .should()
                .dependOnClassesThat()
                .resideInAnyPackage(
                        "org.springframework..",
                        "jakarta.persistence..",
                        "com.fasterxml.jackson..",
                        "tools.jackson..",
                        "io.camunda..")
                .allowEmptyShould(true)
                .because("the domain must stay independent of frameworks (see ADR-0004)");
    }

    /** Inbound adapters must not call outbound adapters directly; they go through use cases. */
    public static ArchRule inboundAdaptersDoNotUseOutboundAdapters(String basePackage) {
        return noClasses()
                .that()
                .resideInAPackage(basePackage + ".adapter.in..")
                .should()
                .dependOnClassesThat()
                .resideInAPackage(basePackage + ".adapter.out..")
                .allowEmptyShould(true);
    }
}
