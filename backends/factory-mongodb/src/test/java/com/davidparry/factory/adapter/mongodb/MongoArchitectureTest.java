package com.davidparry.factory.adapter.mongodb;

import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.junit.ArchTests;

import com.davidparry.factory.contract.ModuleArchitecture;

@AnalyzeClasses(packages = "com.davidparry.factory", importOptions = ModuleArchitecture.ThisModuleOnly.class)
class MongoArchitectureTest {

    @ArchTest
    static final ArchTests module = ArchTests.in(ModuleArchitecture.class);
}
