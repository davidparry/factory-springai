package com.davidparry.factory;

import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import com.davidparry.factory.contract.ModuleArchitecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

/** The rules the application's own classes keep, beside the ones core's ArchitectureTest holds it to. */
@AnalyzeClasses(packages = "com.davidparry.factory", importOptions = ModuleArchitecture.ThisModuleOnly.class)
class AppArchitectureTest {

    @ArchTest
    static final ArchRule agentRuntimeStaysInTheA2aServer = noClasses()
            .that()
            .resideOutsideOfPackages("..a2a..", "..config..")
            .should()
            .dependOnClassesThat()
            .resideInAnyPackage("org.springframework.ai.agent..", "org.springframework.ai.graph..")
            .because("the run's engine is core's graph adapter, and the A2A server is the one place the application "
                    + "speaks Spring AI Agent, to hand a task to that engine");

    @ArchTest
    static final ArchRule a2aProtocolStaysInTheA2aServer = noClasses()
            .that()
            .resideOutsideOfPackage("..a2a..")
            .should()
            .dependOnClassesThat()
            .resideInAPackage("org.a2aproject.sdk..")
            .because("the A2A server is the one place the application speaks the protocol; the rest of it knows "
                    + "runs and their boards, not tasks");
}
