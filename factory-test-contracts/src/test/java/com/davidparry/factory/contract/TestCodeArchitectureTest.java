package com.davidparry.factory.contract;

import java.net.URI;
import java.nio.file.Path;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.Location;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.utility.DockerImageName;

import com.davidparry.factory.contract.fixture.KeepsTheTestRules;
import com.davidparry.factory.contract.fixture.NamesItsOwnImage;
import com.davidparry.factory.contract.fixture.PinsTheRedisImage;
import com.davidparry.factory.contract.fixture.StartsAContainerFromAString;
import com.davidparry.factory.testsupport.TestImages;

import static org.assertj.core.api.Assertions.assertThat;

class TestCodeArchitectureTest {

    @Test
    void testsTakingTheirImagesFromTestImagesPassBothRules() {
        JavaClasses tests = new ClassFileImporter().importClasses(KeepsTheTestRules.class, TestImages.class);

        assertThat(TestCodeArchitecture.onlyTestImagesNamesImages.evaluate(tests).hasViolation()).isFalse();
        assertThat(TestCodeArchitecture.redisContainersFollowTheServerSwitch.evaluate(tests).hasViolation()).isFalse();
    }

    @Test
    void namingAnImageOutsideTestImagesIsRefused() {
        JavaClasses tests = new ClassFileImporter().importClasses(NamesItsOwnImage.class);

        assertThat(TestCodeArchitecture.onlyTestImagesNamesImages.evaluate(tests).getFailureReport().getDetails())
            .singleElement()
            .satisfies(detail -> assertThat(detail).contains(NamesItsOwnImage.class.getName())
                .contains(DockerImageName.class.getName() + ".parse("));
    }

    @Test
    void startingAContainerFromAnImageNameIsRefused() {
        JavaClasses tests = new ClassFileImporter().importClasses(StartsAContainerFromAString.class);

        assertThat(TestCodeArchitecture.onlyTestImagesNamesImages.evaluate(tests).getFailureReport().getDetails())
            .singleElement()
            .satisfies(detail -> assertThat(detail).contains(StartsAContainerFromAString.class.getName())
                .contains(GenericContainer.class.getName() + ".<init>(java.lang.String)"));
    }

    @Test
    void pinningTheRedisImageIsRefused() {
        JavaClasses tests = new ClassFileImporter().importClasses(PinsTheRedisImage.class);

        assertThat(TestCodeArchitecture.onlyTestImagesNamesImages.evaluate(tests).hasViolation()).isFalse();
        assertThat(TestCodeArchitecture.redisContainersFollowTheServerSwitch.evaluate(tests).getFailureReport()
            .getDetails())
            .singleElement()
            .satisfies(detail -> assertThat(detail).contains(PinsTheRedisImage.class.getName())
                .contains(TestImages.class.getName() + ".REDIS"));
    }

    @Test
    void onlyTheModulesOwnCompiledTestsAreImported() {
        TestCodeArchitecture.ThisModuleTestsOnly option = new TestCodeArchitecture.ThisModuleTestsOnly();

        assertThat(option.includes(Location.of(Path.of("target", "test-classes", "com", "x", "ATest.class")
            .toAbsolutePath()))).isTrue();
        assertThat(option.includes(Location.of(Path.of("target", "classes", "com", "x", "A.class").toAbsolutePath())))
            .isFalse();
        assertThat(option.includes(Location.of(URI.create("jar:file:/repo/factory-core-tests.jar!/com/x/ATest.class"))))
            .isFalse();
    }
}
