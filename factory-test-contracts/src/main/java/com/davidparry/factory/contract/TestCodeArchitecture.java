package com.davidparry.factory.contract;

import java.nio.file.Path;
import java.util.Set;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaCall;
import com.tngtech.archunit.core.domain.JavaConstructor;
import com.tngtech.archunit.core.domain.JavaConstructorCall;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.core.importer.Location;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.utility.DockerImageName;

import com.davidparry.factory.testsupport.TestImages;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

/**
 * The rules every technology module and factory-app run over their own tests, integration tests
 * included: only {@link TestImages} names a container image, and a Redis test takes
 * {@link TestImages#redisServer()} rather than reading {@code REDIS}, {@code VALKEY} or
 * {@code REDIS_7_0}, so {@code -Dredis.server} chooses the server for every Redis test. A module's
 * test-code architecture test imports only its own compiled tests, with {@link ThisModuleTestsOnly},
 * and runs both rules.
 *
 * <p>The jdbc module's test:
 *
 * <pre>
 * &#64;AnalyzeClasses(packages = "com.davidparry.factory", importOptions = TestCodeArchitecture.ThisModuleTestsOnly.class)
 * class JdbcTestCodeArchitectureTest {
 *
 *     &#64;ArchTest
 *     static final ArchTests testCode = ArchTests.in(TestCodeArchitecture.class);
 * }
 * </pre>
 */
public final class TestCodeArchitecture {

    private static final Set<String> NAMING = Set.of(JavaConstructor.CONSTRUCTOR_NAME, "parse", "withRegistry",
            "withRepository", "withTag");

    @ArchTest
    public static final ArchRule onlyTestImagesNamesImages = noClasses().that().doNotBelongToAnyOf(TestImages.class)
        .should().callCodeUnitWhere(nameAnImage())
        .orShould().callConstructorWhere(buildAContainerFromAName())
        .because("TestImages pins every image, so a version moves in one place and Redis containers follow "
                + "-Dredis.server");

    @ArchTest
    public static final ArchRule redisContainersFollowTheServerSwitch = noClasses()
        .that().resideOutsideOfPackage(TestImages.class.getPackageName())
        .should().accessField(TestImages.class, "REDIS")
        .orShould().accessField(TestImages.class, "VALKEY")
        .orShould().accessField(TestImages.class, "REDIS_7_0")
        .because("a Redis container takes TestImages.redisServer(), so -Dredis.server runs every Redis test on the "
                + "server it names");

    private TestCodeArchitecture() {
    }

    /** Imports only the tests the module under test compiles, its integration tests included. */
    public static final class ThisModuleTestsOnly implements ImportOption {

        private final String tests = Path.of("target", "test-classes").toAbsolutePath().toUri().getRawPath();

        @Override
        public boolean includes(Location location) {
            return location.contains(this.tests);
        }
    }

    private static DescribedPredicate<JavaCall<?>> nameAnImage() {
        return DescribedPredicate.describe("a DockerImageName built or renamed from a String",
                call -> call.getTargetOwner().isEquivalentTo(DockerImageName.class) && NAMING.contains(call.getName()));
    }

    private static DescribedPredicate<JavaConstructorCall> buildAContainerFromAName() {
        return DescribedPredicate.describe("a container built from an image name String",
                call -> call.getTargetOwner().isAssignableTo(GenericContainer.class)
                        && call.getTarget().getRawParameterTypes().stream().findFirst()
                            .filter(type -> type.isEquivalentTo(String.class))
                            .isPresent());
    }
}
