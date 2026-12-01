package com.davidparry.factory.adapter.redis;

import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.junit.ArchTests;
import com.tngtech.archunit.lang.ArchRule;

import com.davidparry.factory.contract.ModuleArchitecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

@AnalyzeClasses(packages = "com.davidparry.factory", importOptions = ModuleArchitecture.ThisModuleOnly.class)
class RedisArchitectureTest {

    @ArchTest
    static final ArchTests module = ArchTests.in(ModuleArchitecture.class);

    @ArchTest
    static final ArchRule onlyTheContextLocksUseTheLockRegistry = noClasses()
        .that().doNotBelongToAnyOf(RedisContextLocks.class)
        .should().dependOnClassesThat().resideInAPackage("org.springframework.integration..")
        .because("the registry locks with conditional SET and DELEX on Redis 8 and Valkey 9.2 and with Lua scripts on "
                + "older servers, so it stays in the one class whose integration tests run on both servers");
}
