package com.davidparry.factory.arch;

import java.lang.reflect.Field;
import java.time.Duration;
import java.util.List;
import java.util.UUID;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;

import com.davidparry.factory.adapter.agent.ArchitectureTools;
import com.davidparry.factory.adapter.graph.WorkflowView;
import com.davidparry.factory.domain.route.RouteSteps;
import com.davidparry.factory.adapter.llm.ModelLimitsSource;
import com.davidparry.factory.adapter.llm.ProviderSupport;
import com.davidparry.factory.config.ProviderConfig;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

/**
 * The rules that keep the same test suites runnable against every backend.
 *
 * <p>If a cloud, database or broker SDK reaches the domain, the in-memory adapters stop being a
 * faithful stand-in and the Cucumber layer quietly becomes backend-specific. Domain code depending
 * on Spring AI would make the same mistake for models: every test would need a ChatClient instead
 * of an Agent.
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
    static final ArchRule providerSdksStayBehindTheirProviderSupport = noClasses()
            .that()
            .doNotImplement(ProviderSupport.class)
            .and()
            .doNotImplement(ModelLimitsSource.class)
            .and()
            .doNotHaveFullyQualifiedName(ProviderConfig.class.getName())
            .should()
            .dependOnClassesThat()
            .resideInAnyPackage("com.anthropic..", "com.openai..", "org.springframework.ai.anthropic..",
                    "org.springframework.ai.ollama..", "org.springframework.ai.openai..")
            .because("what differs between providers sits in each one's ProviderSupport, so adding a provider "
                    + "edits no shared class");

    @ArchTest
    static final ArchRule agentRuntimeStaysInTheGraphAdapter = noClasses()
            .that()
            .resideOutsideOfPackages("..adapter.graph..", "..config..")
            .should()
            .dependOnClassesThat()
            .resideInAnyPackage("org.springframework.ai.agent..", "org.springframework.ai.graph..")
            .because("the run's engine is one adapter over the domain's steps and gates, so it can change without "
                    + "touching the domain or another adapter");

    @ArchTest
    static final ArchRule nothingUsesJavaUtilLogging = noClasses()
            .should()
            .accessClassesThat()
            .resideInAPackage("java.util.logging..")
            .because("logging goes through SLF4J so content masking stays in one place");

    /**
     * The repository picture is part of readiness. The graph records it and does not read the
     * checkout. Design is shown the narrative and asks for one area through the tool, and the design
     * review reads the design before the technical design is written. The tests are set up, written
     * as scenarios and written as failing unit tests after the technical design.
     */
    private static final List<String> RUN_STEPS = RouteSteps.NAMES;

    @ArchTest
    static final ArchRule theRepositoryPictureLivesWithReadiness = classes()
            .that()
            .haveSimpleNameStartingWith("Architecture")
            .and()
            .haveSimpleNameNotStartingWith("ArchitectureReview")
            .or()
            .haveSimpleName("AreaBrief")
            .or()
            .haveSimpleName("SourceFile")
            .should()
            .resideInAnyPackage("com.davidparry.factory.domain.readiness", "com.davidparry.factory.adapter.readiness",
                    "com.davidparry.factory.adapter.agent")
            .because("the picture, its memory, and the one-area tool belong to the survey");

    @ArchTest
    static final ArchRule theArchitectureReviewLivesWithTesting = classes()
            .that()
            .haveSimpleNameStartingWith("ArchitectureReview")
            .should()
            .resideInAPackage("com.davidparry.factory.domain.testing")
            .because("the review reads what the testing steps wrote, not the survey's picture");

    @ArchTest
    static final ArchRule designDoesNotReadTheRepositoryPicture = noClasses()
            .that()
            .resideInAPackage("..domain.design..")
            .should()
            .dependOnClassesThat()
            .haveSimpleNameStartingWith("Architecture")
            .orShould()
            .dependOnClassesThat()
            .haveSimpleName("AreaBrief")
            .orShould()
            .dependOnClassesThat()
            .haveSimpleName("SourceFile")
            .because("design is shown the picture as text and does not take the types that store it");

    @ArchTest
    static final ArchRule theGraphDoesNotReadTheCheckout = noClasses()
            .that()
            .resideInAPackage("..adapter.graph..")
            .should()
            .dependOnClassesThat()
            .resideInAPackage("..adapter.readiness..")
            .because("the survey step asks SessionRepositories, and the readiness adapter reads the checkout");

    @ArchTest
    static final ArchRule onlyTheReadinessAdapterReadsACheckout = noClasses()
            .that()
            .resideOutsideOfPackage("..adapter.readiness..")
            .should()
            .dependOnClassesThat()
            .haveFullyQualifiedName("com.davidparry.factory.adapter.readiness.ArchitectureFiles")
            .because("hashing a checkout stays behind the survey");

    @ArchTest
    static final ArchRule theAreaToolIsOnlyArchitectureTools = methods()
            .that()
            .haveName("architecture_area")
            .should()
            .beDeclaredInClassesThat()
            .haveFullyQualifiedName(ArchitectureTools.class.getName())
            .allowEmptyShould(false)
            .because("a monolith is read one area at a time, and that read is one tool");

    @ArchTest
    static final ArchRule aRunSurveysTheRepositoryBeforeItRefinesRequirements = classes()
            .that()
            .haveFullyQualifiedName("com.davidparry.factory.adapter.graph.FactoryRoute")
            .should(surveyFirst())
            .because("the repository picture is recorded before requirements are refined, and the later steps stay in order");

    @ArchTest
    static final ArchRule onlyNamedAdaptersStartAProcess = noClasses()
            .that()
            .resideInAnyPackage("com.davidparry.factory..")
            .and()
            .resideOutsideOfPackages("..adapter.readiness..", "..adapter.improvement..", "..domain.readiness..",
                    "..specmcp.project.runner..", "..arch..")
            .should()
            .dependOnClassesThat()
            .haveFullyQualifiedName("java.lang.ProcessBuilder")
            .because("a process is started only by the checkout, the change branch, the spec checkpoint and the build sandbox");

    @ArchTest
    static final ArchRule onlyNamedAdaptersWriteAFile = noClasses()
            .that()
            .resideInAnyPackage("com.davidparry.factory..")
            .and()
            .resideOutsideOfPackage("..arch..")
            .and()
            .haveSimpleNameNotEndingWith("CheckoutJournal")
            .and()
            .haveSimpleNameNotEndingWith("DeliveryCheckout")
            .and()
            .haveSimpleNameNotEndingWith("CheckoutSessions")
            .and()
            .haveSimpleNameNotEndingWith("CheckoutCatalog")
            .and()
            .haveSimpleNameNotEndingWith("CheckoutTesting")
            .and()
            .haveSimpleNameNotEndingWith("FolderRequirements")
            .and()
            .haveSimpleNameNotEndingWith("ProjectFiles")
            .should()
            .callMethod(java.nio.file.Files.class, "writeString", java.nio.file.Path.class,
                    java.lang.CharSequence.class, java.nio.file.OpenOption[].class)
            .because("a file is written only by the checkout journal, the delivery checkout, the catalog, the folder requirements and the project files");

    @ArchTest
    static final ArchRule everyGeneratingAgentDeclaresAJudge = classes()
            .that()
            .haveFullyQualifiedName("com.davidparry.factory.domain.agent.AgentId")
            .should(declaresAJudge())
            .because("a generating agent whose output is kept declares who judges it");

    @ArchTest
    static final ArchRule theWorkflowShapeStartsAtTheSurvey = classes()
            .that()
            .haveFullyQualifiedName("com.davidparry.factory.adapter.graph.WorkflowView")
            .should(shapeStartsAtTheSurvey())
            .because("the admin graph shows the survey before the baseline, on the edge the run actually takes");

    /** The agent packs, found from this class so the rule holds wherever the tests run. */
    private static java.nio.file.Path agents() {
        java.nio.file.Path dir = java.nio.file.Path.of("").toAbsolutePath();
        while (dir != null && !java.nio.file.Files.isDirectory(dir.resolve("factory-core/src/main/resources/agents"))) {
            dir = dir.getParent();
        }
        return dir == null ? java.nio.file.Path.of("src/main/resources/agents")
                : dir.resolve("factory-core/src/main/resources/agents");
    }

    private static ArchCondition<JavaClass> declaresAJudge() {
        return new ArchCondition<>("name a rubric for every agent that writes") {
            @Override
            public void check(JavaClass item, ConditionEvents events) {
                java.util.Set<String> declared = new java.util.HashSet<>();
                try {
                    java.nio.file.Path root = agents();
                    try (java.util.stream.Stream<java.nio.file.Path> files = java.nio.file.Files.walk(root)) {
                        files.filter(path -> path.getFileName().toString().equals("rubric.json"))
                                .forEach(path -> declared.add(path.getParent().getFileName().toString()));
                    }
                }
                catch (java.io.IOException ex) {
                    events.add(SimpleConditionEvent.violated(item, "the rubrics could not be read: " + ex));
                    return;
                }
                java.util.List<String> missing = java.util.List.of("architecture.survey", "readiness",
                        "requirements.catalog", "design-components", "design.risks", "design.task-plan",
                        "design.technical", "tests.setup", "tests.scenarios", "tests.unit",
                        "development.implement", "memory-selector", "improvement.triage").stream()
                        .filter(agent -> !declared.contains(agent)).toList();
                if (!missing.isEmpty()) {
                    events.add(SimpleConditionEvent.violated(item, "these agents declare no judge: " + missing));
                }
            }
        };
    }

    private static ArchCondition<JavaClass> surveyFirst() {
        return new ArchCondition<>("list architecture.survey before readiness and the design steps") {
            @Override
            public void check(JavaClass item, ConditionEvents events) {
                try {
                    Class<?> type = Class.forName(item.getName());
                    Field field = type.getDeclaredField("STEPS");
                    field.setAccessible(true);
                    @SuppressWarnings("unchecked")
                    List<String> steps = (List<String>) field.get(null);
                    if (steps.equals(RUN_STEPS)) {
                        events.add(SimpleConditionEvent.satisfied(item, "FactoryRoute.STEPS surveys the repository first"));
                    }
                    else {
                        events.add(SimpleConditionEvent.violated(item, "FactoryRoute.STEPS is " + steps));
                    }
                }
                catch (ReflectiveOperationException ex) {
                    events.add(SimpleConditionEvent.violated(item, ex.toString()));
                }
            }
        };
    }

    private static ArchCondition<JavaClass> shapeStartsAtTheSurvey() {
        return new ArchCondition<>("start at architecture.survey and record that survey before readiness") {
            @Override
            public void check(JavaClass item, ConditionEvents events) {
                WorkflowView.Shape shape = WorkflowView.shape();
                List<String> ids = shape.nodes().stream().map(node -> node.id()).toList();
                boolean order = ids.size() > RUN_STEPS.size() && ids.subList(1, 1 + RUN_STEPS.size()).equals(RUN_STEPS);
                boolean recorded = shape.edges().stream()
                        .anyMatch(edge -> edge.from().equals("architecture.survey") && edge.to().equals("security.review")
                                && edge.label().equals("survey recorded"));
                if (order && recorded) {
                    events.add(SimpleConditionEvent.satisfied(item, "the workflow shape surveys the repository first"));
                }
                else {
                    events.add(SimpleConditionEvent.violated(item,
                            "the workflow shape does not survey the repository before readiness"));
                }
            }
        };
    }
}
