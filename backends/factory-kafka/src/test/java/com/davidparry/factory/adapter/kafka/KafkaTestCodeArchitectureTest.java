package com.davidparry.factory.adapter.kafka;

import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.junit.ArchTests;

import com.davidparry.factory.contract.TestCodeArchitecture;

@AnalyzeClasses(packages = "com.davidparry.factory", importOptions = TestCodeArchitecture.ThisModuleTestsOnly.class)
class KafkaTestCodeArchitectureTest {

    @ArchTest
    static final ArchTests testCode = ArchTests.in(TestCodeArchitecture.class);
}
