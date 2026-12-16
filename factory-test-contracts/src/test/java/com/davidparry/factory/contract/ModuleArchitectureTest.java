package com.davidparry.factory.contract;

import java.net.URI;
import java.nio.file.Path;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.core.importer.Location;
import com.tngtech.archunit.lang.ArchRule;
import org.junit.jupiter.api.Test;
import org.springframework.ai.agent.ExecutionContext;
import org.springframework.context.annotation.Bean;
import org.springframework.modulith.core.ApplicationModules;
import org.springframework.stereotype.Component;

import com.davidparry.factory.backend.ConditionalOnBackend;
import com.davidparry.factory.backend.CoreModule;
import com.davidparry.factory.contract.fixture.BringsAModelProvider;
import com.davidparry.factory.contract.fixture.BringsAModelProviderAndAClient;
import com.davidparry.factory.contract.fixture.DrivesARun;
import com.davidparry.factory.contract.fixture.KeepsTheRules;
import com.davidparry.factory.contract.fixture.ReachesAnotherModule;
import com.davidparry.factory.contract.fixture.ReachesIntoAModule;
import com.davidparry.factory.contract.fixture.ReadsTheSystemClock;
import com.davidparry.factory.contract.fixture.ScannedComponent;
import com.davidparry.factory.contract.fixture.UnnamedPartAdapter;
import com.davidparry.factory.contract.fixture.WiresByTheRules;
import com.davidparry.factory.contract.fixture.WiresWithoutABackend;
import com.davidparry.factory.contract.fixture.modules.alpha.internal.Internal;
import com.davidparry.factory.domain.fixture.DomainClassInAModule;

import static org.assertj.core.api.Assertions.assertThat;

class ModuleArchitectureTest {

    @Test
    void aModuleKeepingTheRulesPassesThemAll() {
        JavaClasses module = new ClassFileImporter().importClasses(KeepsTheRules.class, WiresByTheRules.class);

        assertThat(ModuleArchitecture.declaresNoDomainClasses.evaluate(module).hasViolation()).isFalse();
        assertThat(ModuleArchitecture.dependsOnNoOtherFactoryModule.evaluate(module).hasViolation()).isFalse();
        assertThat(ModuleArchitecture.readsTimeFromTheInjectedClock.evaluate(module).hasViolation()).isFalse();
        assertThat(ModuleArchitecture.leavesTheAgentRuntimeToCore.evaluate(module).hasViolation()).isFalse();
        assertThat(ModuleArchitecture.usesOnlyWhatEachDomainModuleExposes.evaluate(module).hasViolation()).isFalse();
        assertThat(ModuleArchitecture.autoConfigurationsWaitForTheirBackend.evaluate(module).hasViolation()).isFalse();
        assertThat(ModuleArchitecture.onlyAutoConfigurationsDeclareBeans.evaluate(module).hasViolation()).isFalse();
        assertThat(ModuleArchitecture.partAdaptersNameTheirPart.evaluate(module).hasViolation()).isFalse();
    }

    @Test
    void aDomainClassInAModuleIsRefused() {
        JavaClasses module = new ClassFileImporter().importClasses(DomainClassInAModule.class);

        assertThat(ModuleArchitecture.declaresNoDomainClasses.evaluate(module).hasViolation()).isTrue();
    }

    @Test
    void reachingAFactoryClassOutsideTheModuleAndCoreIsRefused() {
        JavaClasses module = new ClassFileImporter().importClasses(ReachesAnotherModule.class);

        assertThat(ModuleArchitecture.dependsOnNoOtherFactoryModule.evaluate(module).getFailureReport().getDetails())
            .anySatisfy(detail -> assertThat(detail).contains(ContractNames.class.getName())
                .contains("in neither this module nor core"));
    }

    @Test
    void readingTheSystemClockIsRefused() {
        JavaClasses module = new ClassFileImporter().importClasses(ReadsTheSystemClock.class);

        assertThat(ModuleArchitecture.readsTimeFromTheInjectedClock.evaluate(module).hasViolation()).isTrue();
    }

    @Test
    void reachingARunsEngineFromAModuleIsRefused() {
        JavaClasses module = new ClassFileImporter().importClasses(DrivesARun.class);

        assertThat(ModuleArchitecture.leavesTheAgentRuntimeToCore.evaluate(module).getFailureReport().getDetails())
            .anySatisfy(detail -> assertThat(detail).contains(DrivesARun.class.getName())
                .contains(ExecutionContext.class.getName()));
    }

    @Test
    void anAutoConfigurationThatDoesNotWaitForItsBackendIsRefused() {
        JavaClasses module = new ClassFileImporter().importClasses(WiresWithoutABackend.class);

        assertThat(ModuleArchitecture.autoConfigurationsWaitForTheirBackend.evaluate(module).getFailureReport()
            .getDetails())
            .singleElement()
            .satisfies(detail -> assertThat(detail).contains(WiresWithoutABackend.class.getName())
                .contains(ConditionalOnBackend.class.getSimpleName()));
    }

    @Test
    void anAutoConfigurationBringingOnlyAModelProviderWaitsForNoBackend() {
        JavaClasses module = new ClassFileImporter().importClasses(BringsAModelProvider.class);

        assertThat(ModuleArchitecture.autoConfigurationsWaitForTheirBackend.evaluate(module).hasViolation()).isFalse();
        assertThat(ModuleArchitecture.partAdaptersNameTheirPart.evaluate(module).hasViolation()).isFalse();
    }

    @Test
    void aModelProvidersAutoConfigurationThatBuildsAnythingElseStillWaitsForItsBackend() {
        JavaClasses module = new ClassFileImporter().importClasses(BringsAModelProviderAndAClient.class);

        assertThat(ModuleArchitecture.autoConfigurationsWaitForTheirBackend.evaluate(module).getFailureReport()
            .getDetails())
            .singleElement()
            .satisfies(detail -> assertThat(detail).contains(BringsAModelProviderAndAClient.class.getName())
                .contains(ConditionalOnBackend.class.getSimpleName()));
    }

    @Test
    void aComponentOrBeanOutsideAnAutoConfigurationIsRefused() {
        JavaClasses module = new ClassFileImporter().importClasses(ScannedComponent.class);

        assertThat(ModuleArchitecture.onlyAutoConfigurationsDeclareBeans.evaluate(module).getFailureReport()
            .getDetails())
            .hasSize(2)
            .anySatisfy(detail -> assertThat(detail).contains(ScannedComponent.class.getName())
                .contains("@" + Component.class.getSimpleName()))
            .anySatisfy(detail -> assertThat(detail).contains(ScannedComponent.class.getName() + ".scanned()")
                .contains("@" + Bean.class.getSimpleName()));
    }

    @Test
    void anAdapterBeanThatNamesNoComponentIsRefused() {
        JavaClasses module = new ClassFileImporter().importClasses(UnnamedPartAdapter.class);

        assertThat(ModuleArchitecture.autoConfigurationsWaitForTheirBackend.evaluate(module).hasViolation()).isFalse();
        assertThat(ModuleArchitecture.partAdaptersNameTheirPart.evaluate(module).getFailureReport().getDetails())
            .singleElement()
            .satisfies(detail -> assertThat(detail).contains(UnnamedPartAdapter.class.getName() + ".fixtureContexts(")
                .contains("names no component"));
    }

    @Test
    void reachingIntoAnApplicationModulesInternalPackageIsRefused() {
        JavaClasses module = new ClassFileImporter().importClasses(ReachesIntoAModule.class);
        ArchRule rule = ModuleArchitecture.usesOnlyWhatEachModuleExposes(ApplicationModules.of(
                "com.davidparry.factory.contract.fixture.modules", new ImportOption.OnlyIncludeTests()));

        assertThat(rule.evaluate(module).getFailureReport().getDetails())
            .isNotEmpty()
            .allSatisfy(detail -> assertThat(detail).contains(Internal.class.getName())
                .contains("which module alpha does not expose"));
    }

    @Test
    void aClassThatCannotBeLoadedIsNotCores() {
        assertThat(ModuleArchitecture.inCore("com.davidparry.factory.NoSuchClass")).isFalse();
        assertThat(ModuleArchitecture.inCore(CoreModule.class.getName())).isTrue();
    }

    @Test
    void onlyTheModulesOwnCompiledClassesAreImported() {
        ModuleArchitecture.ThisModuleOnly option = new ModuleArchitecture.ThisModuleOnly();

        assertThat(option.includes(Location.of(Path.of("target", "classes", "com", "x", "A.class").toAbsolutePath())))
            .isTrue();
        assertThat(option.includes(Location.of(Path.of("target", "test-classes", "com", "x", "A.class").toAbsolutePath())))
            .isFalse();
        assertThat(option.includes(Location.of(URI.create("jar:file:/repo/factory-core.jar!/com/x/A.class")))).isFalse();
    }

    @Test
    void theDomainModulesAreReadFromCoresOwnClassesOnly() {
        ModuleArchitecture.CoreOnly option = new ModuleArchitecture.CoreOnly();
        String core = CoreModule.class.getProtectionDomain().getCodeSource().getLocation().toString();
        String coreTests = core.endsWith(".jar") ? "jar:" + core.replaceFirst("\\.jar$", "-tests.jar") + "!/"
                : core.replaceFirst("classes/$", "test-classes/");

        assertThat(option.includes(Location.of(CoreModule.class.getResource("CoreModule.class")))).isTrue();
        assertThat(option.includes(Location.of(URI.create(coreTests + "com/x/ATest.class")))).isFalse();
        assertThat(option.includes(Location.of(URI.create("jar:file:/repo/factory-jdbc.jar!/com/x/A.class")))).isFalse();
    }
}
