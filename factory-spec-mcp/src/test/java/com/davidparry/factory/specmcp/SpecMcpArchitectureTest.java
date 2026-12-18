package com.davidparry.factory.specmcp;

import java.nio.file.Files;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.specmcp.rules.fixture.BreaksEveryRule;
import com.davidparry.factory.specmcp.tools.SpecTools;
import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.domain.JavaMethodCall;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * The server is built in layers, each using only those below it: the catalog's model and files, the rules
 * that judge requirements, the feature files read beside them, the project's build and tests, the tools
 * that put them together, and the server on top. The rules never touch the disk, only the catalog writes
 * to it, only the test runner starts a process, and nothing prints to standard output, which carries the
 * protocol.
 */
@AnalyzeClasses(packages = "com.davidparry.factory.specmcp", importOptions = ImportOption.DoNotIncludeTests.class)
class SpecMcpArchitectureTest {

    private static final Set<String> CHANGES = Set.of("write", "newOutputStream", "newBufferedWriter", "move", "copy",
            "delete", "create", "set");

    @ArchTest
    static final ArchRule eachLayerUsesOnlyThoseBelowIt = layeredArchitecture().consideringOnlyDependenciesInLayers()
        .layer("Server").definedBy("com.davidparry.factory.specmcp")
        .layer("Tools").definedBy("com.davidparry.factory.specmcp.tools..")
        .layer("Project").definedBy("com.davidparry.factory.specmcp.project..")
        .layer("Features").definedBy("com.davidparry.factory.specmcp.features..")
        .layer("Rules").definedBy("com.davidparry.factory.specmcp.rules..")
        .layer("Catalog").definedBy("com.davidparry.factory.specmcp.catalog..")
        .whereLayer("Server").mayNotBeAccessedByAnyLayer()
        .whereLayer("Tools").mayOnlyBeAccessedByLayers("Server")
        .whereLayer("Project").mayOnlyBeAccessedByLayers("Server", "Tools")
        .whereLayer("Features").mayOnlyBeAccessedByLayers("Tools", "Project")
        .whereLayer("Rules").mayOnlyBeAccessedByLayers("Features", "Tools")
        .because("a layer that reached up would tie the catalog's format or the rules to the protocol on top");

    @ArchTest
    static final ArchRule onlyTheRunnerStartsProcesses = noClasses()
        .that().resideOutsideOfPackage("com.davidparry.factory.specmcp.project.runner..")
        .should().dependOnClassesThat().areAssignableTo(ProcessBuilder.class)
        .orShould().callMethodWhere(DescribedPredicate.describe("Runtime.exec",
                (JavaMethodCall call) -> call.getTargetOwner().isEquivalentTo(Runtime.class)
                        && "exec".equals(call.getName())))
        .because("run_tests starts the one process this server starts, from the signatures' command, with a cleared "
                + "environment and a timeout");

    @ArchTest
    static final ArchRule theRulesNeverTouchTheDisk = noClasses()
        .that().resideInAPackage("com.davidparry.factory.specmcp.rules..")
        .should().dependOnClassesThat().resideInAPackage("java.nio.file..")
        .because("the rules judge what they are handed, so they decide the same on any catalog and any disk");

    @ArchTest
    static final ArchRule onlyTheCatalogWritesFiles = noClasses()
        .that().resideOutsideOfPackage("com.davidparry.factory.specmcp.catalog..")
        .should().callMethodWhere(DescribedPredicate.describe("a Files method that changes the disk",
                (JavaMethodCall call) -> call.getTargetOwner().isEquivalentTo(Files.class)
                        && CHANGES.stream().anyMatch(call.getName()::startsWith)))
        .because("CatalogFiles keeps every write inside the spec directory and replaces each file in one move");

    @ArchTest
    static final ArchRule nothingPrintsToStandardOutput = noClasses()
        .should().accessField(System.class, "out")
        .because("standard output carries the protocol, so a stray line would break the client's next read");

    @Test
    void aRulesClassThatReachesUpAndOntoTheDiskBreaksEveryRule() {
        JavaClasses fixture = new ClassFileImporter().importClasses(BreaksEveryRule.class, SpecTools.class);

        assertThat(eachLayerUsesOnlyThoseBelowIt.evaluate(fixture).getFailureReport().getDetails())
            .anySatisfy(detail -> assertThat(detail).contains(BreaksEveryRule.class.getName())
                .contains(SpecTools.class.getName()));
        assertThat(theRulesNeverTouchTheDisk.evaluate(fixture).getFailureReport().getDetails())
            .anySatisfy(detail -> assertThat(detail).contains(Files.class.getName()));
        assertThat(onlyTheCatalogWritesFiles.evaluate(fixture).getFailureReport().getDetails())
            .anySatisfy(detail -> assertThat(detail).contains(Files.class.getName() + ".writeString("));
        assertThat(nothingPrintsToStandardOutput.evaluate(fixture).getFailureReport().getDetails())
            .anySatisfy(detail -> assertThat(detail).contains(System.class.getName() + ".out"));
        assertThat(onlyTheRunnerStartsProcesses.evaluate(fixture).getFailureReport().getDetails())
            .anySatisfy(detail -> assertThat(detail).contains(ProcessBuilder.class.getName()))
            .anySatisfy(detail -> assertThat(detail).contains(Runtime.class.getName() + ".exec("));
    }
}
