package com.davidparry.factory.arch;

import java.time.Duration;
import java.util.UUID;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

/**
 * The rules that keep the same test suites runnable against every backend.
 *
 * <p>If a cloud, database or broker SDK reaches the domain, the in-memory adapters stop being a
 * faithful stand-in and the Cucumber layer quietly becomes backend-specific. Domain code depending
 * on Spring AI or Embabel would make the same mistake for models and agents: every domain test would
 * need an agent platform instead of plain objects.
 *
 * <p>Three rules hold code to the domain modules DomainModulesTest verifies: every domain package
 * declares its module, only package-info files use Spring Modulith, and code outside the domain uses
 * only the types each module exposes.
 */
@AnalyzeClasses(packages = "com.davidparry.factory", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    @ArchTest
    static final ArchRule domainIsFreeOfBackendSdks = noClasses()
            .that()
            .resideInAPackage("..domain..")
            .should()
            .dependOnClassesThat()
            .resideInAnyPackage("software.amazon..", "com.amazonaws..", "com.google.cloud..", "com.google.api..",
                    "io.awspring..", "org.apache.kafka..", "org.springframework.kafka..", "io.lettuce..",
                    "redis.clients..", "org.springframework.data.redis..", "org.springframework.integration..",
                    "com.mongodb..", "org.bson..", "org.springframework.data.mongodb..", "com.azure..",
                    "tools.jackson.dataformat.yaml..", "org.snakeyaml..")
            .because("the domain must run unchanged on every backend, and in memory");

    @ArchTest
    static final ArchRule domainDoesNotDependOnAdapters = noClasses()
            .that()
            .resideInAPackage("..domain..")
            .should()
            .dependOnClassesThat()
            .resideInAPackage("..adapter..")
            .because("ports point inwards: adapters depend on the domain, never the reverse");

    @ArchTest
    static final ArchRule domainIsFreeOfSpringBootInfrastructure = noClasses()
            .that()
            .resideInAPackage("..domain..")
            .should()
            .dependOnClassesThat()
            .resideInAnyPackage("org.springframework.boot..", "org.springframework.web..", "org.springframework.ai..",
                    "org.springframework.context..", "org.springframework.beans..", "org.springframework.stereotype..",
                    "org.springframework.jdbc..", "org.flywaydb..", "org.postgresql..")
            .because("domain rules are plain Java, so unit tests need no application context");

    @ArchTest
    static final ArchRule domainIsFreeOfEmbabel = noClasses()
            .that()
            .resideInAPackage("..domain..")
            .should()
            .dependOnClassesThat()
            .resideInAPackage("com.embabel..")
            .because("Embabel runs the factory from the adapters; the domain's records and rules stay plain Java "
                    + "the factory owns");

    @ArchTest
    static final ArchRule embabelIsReachedOnlyFromAdaptersWiringAndMeters = noClasses()
            .that()
            .resideOutsideOfPackages("..adapter..", "..config..", "..observability..")
            .should()
            .dependOnClassesThat()
            .resideInAPackage("com.embabel..")
            .because("the adapters implement Embabel's and DICE's SPIs, configuration wires them, and the meters"
                    + " listen to Embabel's events; backend selection stays plain Spring");

    @ArchTest
    static final ArchRule domainDoesNotDependOnConfig = noClasses()
            .that()
            .resideInAPackage("..domain..")
            .should()
            .dependOnClassesThat()
            .resideInAPackage("..config..")
            .because("the domain depends on ports, and configuration wires adapters onto those ports");

    @ArchTest
    static final ArchRule domainPackagesAreFreeOfCycles = slices()
            .matching("com.davidparry.factory.domain.(*)..")
            .should()
            .beFreeOfCycles()
            .because("each domain package builds on the ones below it, so a package can be read and tested on its own");

    @ArchTest
    static final ArchRule domainClassesBelongToADeclaredModule =
            DomainModules.classesBelongToADeclaredModule(DomainModules.DOMAIN);

    @ArchTest
    static final ArchRule domainUsesSpringModulithOnlyToDeclareModules = noClasses()
            .that()
            .resideInAPackage("..domain..")
            .and()
            .doNotHaveSimpleName("package-info")
            .should()
            .dependOnClassesThat()
            .resideInAPackage("org.springframework.modulith..")
            .because("a module is declared in its package-info, and domain types stay plain Java with no Modulith"
                    + " events or listeners");

    @ArchTest
    static final ArchRule codeOutsideTheDomainUsesOnlyExposedModuleTypes =
            DomainModules.outsideCodeUsesOnlyExposedTypes(DomainModules.MODEL, DomainModules.DOMAIN);

    @ArchTest
    static final ArchRule timeIsReadThroughAnInjectedClock = noClasses()
            .should()
            .callMethod(System.class, "currentTimeMillis")
            .because("round caps and timeouts must be testable without sleeping, so time comes from a Clock");

    @ArchTest
    static final ArchRule domainIdsAreNotRandom = noClasses()
            .that()
            .resideInAPackage("..domain..")
            .should()
            .callMethod(UUID.class, "randomUUID")
            .because("ids reach the domain from its callers, so a test can name the work it asserts on");

    @ArchTest
    static final ArchRule domainPausesThroughTheSleeper = noClasses()
            .that()
            .resideInAPackage("..domain..")
            .should()
            .callMethod(Thread.class, "sleep", long.class)
            .orShould()
            .callMethod(Thread.class, "sleep", long.class, int.class)
            .orShould()
            .callMethod(Thread.class, "sleep", Duration.class)
            .because("retry pauses go through the Sleeper port, so retry tests run without waiting");

    @ArchTest
    static final ArchRule providerSdksStayInTheModelLayer = noClasses()
            .that()
            .resideOutsideOfPackage("com.davidparry.factory.adapter.llm..")
            .and()
            .doNotHaveFullyQualifiedName("com.davidparry.factory.adapter.pass.StepFailures")
            .and()
            .doNotHaveFullyQualifiedName("com.davidparry.factory.config.LlmConfig")
            .should()
            .dependOnClassesThat()
            .resideInAnyPackage("com.anthropic..", "com.openai..", "org.springframework.ai.anthropic..",
                    "org.springframework.ai.ollama..", "org.springframework.ai.openai..")
            .because("each provider's Embabel LlmService is built by its ProviderModels, and only StepFailures "
                    + "reads the provider SDKs' errors to sort a failed try");

    @ArchTest
    static final ArchRule nothingUsesJavaUtilLogging = noClasses()
            .should()
            .accessClassesThat()
            .resideInAPackage("java.util.logging..")
            .because("logging goes through SLF4J so content masking stays in one place");
}
