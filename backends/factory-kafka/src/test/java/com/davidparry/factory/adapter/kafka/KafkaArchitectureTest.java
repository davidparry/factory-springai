package com.davidparry.factory.adapter.kafka;

import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.junit.ArchTests;

import com.davidparry.factory.contract.ModuleArchitecture;

@AnalyzeClasses(packages = "com.davidparry.factory", importOptions = ModuleArchitecture.ThisModuleOnly.class)
class KafkaArchitectureTest {

    @ArchTest
    static final ArchTests module = ArchTests.in(ModuleArchitecture.class);
}
