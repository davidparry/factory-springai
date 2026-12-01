package com.davidparry.factory.arch;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;
import org.junit.jupiter.api.Test;
import org.springframework.modulith.NamedInterface;
import org.springframework.modulith.core.ApplicationModules;

import com.davidparry.factory.arch.fixture.ReachesIntoAModule;
import com.davidparry.factory.arch.fixture.UsesAnExposedType;
import com.davidparry.factory.arch.fixture.domain.SitsInTheDomainRoot;
import com.davidparry.factory.arch.fixture.domain.anonymous.SitsInAModuleWithoutAnId;
import com.davidparry.factory.arch.fixture.domain.declared.UsesSpringModulith;
import com.davidparry.factory.arch.fixture.domain.open.SitsInAnOpenModule;
import com.davidparry.factory.arch.fixture.domain.undeclared.SitsInAnUndeclaredPackage;
import com.davidparry.factory.arch.fixture.modules.alpha.internal.Internal;

import static org.assertj.core.api.Assertions.assertThat;

class DomainModuleRulesTest {

    private static final String DOMAIN = "com.davidparry.factory.arch.fixture.domain";

    private static final String MODULES = "com.davidparry.factory.arch.fixture.modules";

    private static final ArchRule BELONG_TO_A_DECLARED_MODULE = DomainModules.classesBelongToADeclaredModule(DOMAIN);

    private static final ArchRule USE_ONLY_EXPOSED_TYPES = DomainModules.outsideCodeUsesOnlyExposedTypes(
            ApplicationModules.of(MODULES, new ImportOption.OnlyIncludeTests()), MODULES);

    @Test
    void aDeclaredModuleAndItsSubPackagesPass() {
        JavaClasses declared = new ClassFileImporter().importPackages(DOMAIN + ".declared");

        assertThat(BELONG_TO_A_DECLARED_MODULE.evaluate(declared).hasViolation()).isFalse();
    }

    @Test
    void aDomainClassOutsideADeclaredModuleIsRefused() {
        JavaClasses domain = new ClassFileImporter().importPackages(DOMAIN);

        assertThat(BELONG_TO_A_DECLARED_MODULE.evaluate(domain).getFailureReport().getDetails())
            .containsExactlyInAnyOrder(
                    SitsInTheDomainRoot.class.getName() + " sits in " + DOMAIN + " itself, outside every module",
                    SitsInAnUndeclaredPackage.class.getName() + " sits in " + DOMAIN
                            + ".undeclared, whose package-info declares no @ApplicationModule",
                    SitsInAnOpenModule.class.getName() + " sits in " + DOMAIN
                            + ".open, whose @ApplicationModule declares no allowedDependencies",
                    SitsInAModuleWithoutAnId.class.getName() + " sits in " + DOMAIN
                            + ".anonymous, whose @ApplicationModule declares no id");
    }

    @Test
    void onlyAPackageInfoInTheDomainMayUseSpringModulith() {
        JavaClasses domain = new ClassFileImporter().importPackages(DOMAIN);

        assertThat(ArchitectureTest.domainUsesSpringModulithOnlyToDeclareModules.evaluate(domain).getFailureReport()
            .getDetails())
            .isNotEmpty()
            .allSatisfy(detail -> assertThat(detail).contains(UsesSpringModulith.class.getName())
                .contains(NamedInterface.class.getName()));
    }

    @Test
    void codeOutsideTheModulesMayUseWhatAModuleExposes() {
        JavaClasses outside = new ClassFileImporter().importClasses(UsesAnExposedType.class);

        assertThat(USE_ONLY_EXPOSED_TYPES.evaluate(outside).hasViolation()).isFalse();
    }

    @Test
    void reachingIntoAModulesInternalPackageIsRefused() {
        JavaClasses outside = new ClassFileImporter().importClasses(ReachesIntoAModule.class);

        assertThat(USE_ONLY_EXPOSED_TYPES.evaluate(outside).getFailureReport().getDetails())
            .isNotEmpty()
            .allSatisfy(detail -> assertThat(detail).contains(Internal.class.getName())
                .contains("which module alpha does not expose"));
    }
}
