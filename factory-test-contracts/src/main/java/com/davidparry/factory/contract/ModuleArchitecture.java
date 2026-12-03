package com.davidparry.factory.contract;

import java.net.URL;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZonedDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.Dependency;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.core.importer.Location;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.CompositeArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.modulith.core.ApplicationModules;
import org.springframework.stereotype.Component;

import com.davidparry.factory.adapter.llm.ProviderModels;
import com.davidparry.factory.backend.ConditionalOnBackend;
import com.davidparry.factory.backend.CoreModule;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noMethods;

/**
 * The rules every technology module runs over its own classes. A module declares no domain classes,
 * depends on no factory class but its own and core's, takes the time from the injected
 * {@code Clock}, uses only what each domain module exposes, and declares beans only in
 * auto-configurations that wait for a component to choose one of its backends, each bean that is
 * one of core's types, or one of the Embabel ports core stores through, naming the components it serves; a model provider's support neither waits nor
 * names a component, because it is built whenever its module is packaged. A module's architecture
 * test imports only its own compiled classes, with {@link ThisModuleOnly}, and runs every rule here.
 *
 * <p>The jdbc module's test:
 *
 * <pre>
 * &#64;AnalyzeClasses(packages = "com.davidparry.factory", importOptions = ModuleArchitecture.ThisModuleOnly.class)
 * class JdbcArchitectureTest {
 *
 *     &#64;ArchTest
 *     static final ArchTests module = ArchTests.in(ModuleArchitecture.class);
 * }
 * </pre>
 */
public final class ModuleArchitecture {

    private static final String FACTORY = "com.davidparry.factory.";

    private static final URL CORE = CoreModule.class.getProtectionDomain().getCodeSource().getLocation();

    /** The Embabel and DICE ports a module adapts for one component, held to the same rule as core's own types. */
    private static final Set<String> EMBABEL_PORTS = Set.of("com.embabel.agent.spi.ContextRepository",
            "com.embabel.agent.spi.persistence.AgentProcessSnapshotStore",
            "com.embabel.dice.proposition.PropositionRepository");

    @ArchTest
    public static final ArchRule declaresNoDomainClasses = noClasses().should()
        .resideInAPackage("com.davidparry.factory.domain..")
        .because("the domain belongs to core, so every backend runs the same rules");

    @ArchTest
    public static final ArchRule dependsOnNoOtherFactoryModule = classes().should(dependOnlyOnItselfAndCore())
        .because("a module plugs into core's ports; reaching into another module would make packaging one "
                + "require the other");

    @ArchTest
    public static final ArchRule readsTimeFromTheInjectedClock = noClasses().should()
        .callMethod(System.class, "currentTimeMillis")
        .orShould().callMethod(Instant.class, "now")
        .orShould().callMethod(LocalDate.class, "now")
        .orShould().callMethod(LocalDateTime.class, "now")
        .orShould().callMethod(OffsetDateTime.class, "now")
        .orShould().callMethod(ZonedDateTime.class, "now")
        .orShould().callMethod(Clock.class, "systemUTC")
        .orShould().callMethod(Clock.class, "systemDefaultZone")
        .because("time comes from the Clock core injects, so tests decide what time it is");

    @ArchTest
    public static final ArchRule usesOnlyWhatEachDomainModuleExposes = usesOnlyWhatEachModuleExposes(
            ApplicationModules.of(FACTORY + "domain", new CoreOnly()));

    @ArchTest
    public static final ArchRule autoConfigurationsWaitForTheirBackend = classes()
        .that().areAnnotatedWith(AutoConfiguration.class).and(DescribedPredicate.not(declareOnlyProviderModels()))
        .should().beAnnotatedWith(ConditionalOnBackend.class)
        .allowEmptyShould(true)
        .because("a module on the classpath stays idle until a component names one of its backends, so one jar can "
                + "carry every module. A model provider's models are built whenever its module is packaged, as core's "
                + "providers' are, because settings choose a provider per role and no backend names it");

    @ArchTest
    public static final ArchRule onlyAutoConfigurationsDeclareBeans = CompositeArchRule
        .of(noClasses().that().areNotAnnotatedWith(AutoConfiguration.class)
            .should().beMetaAnnotatedWith(Component.class))
        .and(noMethods().that().areDeclaredInClassesThat().areNotAnnotatedWith(AutoConfiguration.class)
            .should().beAnnotatedWith(Bean.class))
        .because("the application's component scan reaches every module's package, so a component or bean outside "
                + "an auto-configuration would be built whichever backends are chosen");

    @ArchTest
    public static final ArchRule partAdaptersNameTheirPart = methods()
        .that().areAnnotatedWith(Bean.class).and(returnOneOfCoresTypes())
        .and(DescribedPredicate.not(returnAProviderModels()))
        .should(nameTheComponentsTheyServe())
        .allowEmptyShould(true)
        .because("a bean that is one of core's types is one component's adapter, so it is built only for the "
                + "components that choose its backend; a provider's models serve roles, not a component");

    private ModuleArchitecture() {
    }

    /** The module's classes use only the types each of the given application modules exposes. */
    static ArchRule usesOnlyWhatEachModuleExposes(ApplicationModules modules) {
        return classes().should(useOnlyExposedTypesOf(modules))
            .because("a domain module's sub-packages are its own, so a module uses what each one exposes, as core's "
                    + "adapters do");
    }

    /** Imports only the classes the module under test compiles, not core's or any other jar's. */
    public static final class ThisModuleOnly implements ImportOption {

        private final String classes = Path.of("target", "classes").toAbsolutePath().toUri().getRawPath();

        @Override
        public boolean includes(Location location) {
            return location.contains(this.classes);
        }
    }

    /**
     * Imports only core's own compiled classes. Some modules also put core's tests jar on their classpath, and
     * its tests sit in the domain packages.
     */
    static final class CoreOnly implements ImportOption {

        private final String core = CoreModule.class.getProtectionDomain().getCodeSource().getLocation().getPath();

        @Override
        public boolean includes(Location location) {
            return location.contains(this.core);
        }
    }

    private static ArchCondition<JavaClass> useOnlyExposedTypesOf(ApplicationModules modules) {
        return new ArchCondition<>("use only the types each domain module exposes") {

            @Override
            public void check(JavaClass item, ConditionEvents events) {
                for (Dependency dependency : item.getDirectDependenciesFromSelf()) {
                    String target = dependency.getTargetClass().getBaseComponentType().getName();
                    modules.getModuleByType(target)
                        .filter(module -> module.getType(target).filter(module::isExposed).isEmpty())
                        .ifPresent(module -> events.add(SimpleConditionEvent.violated(dependency,
                                dependency.getDescription() + ", which module " + module.getIdentifier()
                                        + " does not expose")));
                }
            }
        };
    }

    private static DescribedPredicate<JavaMethod> returnAProviderModels() {
        return DescribedPredicate.describe("return a provider's models",
                method -> method.getRawReturnType().isAssignableTo(ProviderModels.class));
    }

    private static DescribedPredicate<JavaClass> declareOnlyProviderModels() {
        return DescribedPredicate.describe("declare only providers' models", type -> {
            List<JavaMethod> beans = type.getMethods().stream().filter(method -> method.isAnnotatedWith(Bean.class))
                .toList();
            return !beans.isEmpty() && beans.stream().allMatch(returnAProviderModels());
        });
    }

    private static DescribedPredicate<JavaMethod> returnOneOfCoresTypes() {
        DescribedPredicate<JavaClass> core = DescribedPredicate.describe("one of core's types",
                type -> type.getName().startsWith(FACTORY) && inCore(type.getName())
                        || EMBABEL_PORTS.contains(type.getName()));
        return DescribedPredicate.describe("return one of core's types",
                method -> method.getRawReturnType().isAssignableTo(core));
    }

    private static ArchCondition<JavaMethod> nameTheComponentsTheyServe() {
        return new ArchCondition<>("name the components they serve in @ConditionalOnBackend") {

            @Override
            public void check(JavaMethod method, ConditionEvents events) {
                boolean named = method.tryGetAnnotationOfType(ConditionalOnBackend.class)
                    .map(condition -> condition.component().length > 0)
                    .orElse(false);
                if (!named) {
                    events.add(SimpleConditionEvent.violated(method, method.getDescription()
                            + " returns one of core's types but names no component in @ConditionalOnBackend"));
                }
            }
        };
    }

    private static boolean inCore(String className) {
        try {
            Class<?> type = Class.forName(className, false, ModuleArchitecture.class.getClassLoader());
            return Objects.equals(CORE, type.getProtectionDomain().getCodeSource().getLocation());
        }
        catch (ClassNotFoundException | LinkageError ex) {
            return false;
        }
    }

    private static ArchCondition<JavaClass> dependOnlyOnItselfAndCore() {
        return new ArchCondition<>("depend on no factory classes but their module's and core's") {

            private Set<String> own = Set.of();

            @Override
            public void init(Collection<JavaClass> allObjectsToTest) {
                this.own = allObjectsToTest.stream().map(JavaClass::getName).collect(Collectors.toSet());
            }

            @Override
            public void check(JavaClass item, ConditionEvents events) {
                for (Dependency dependency : item.getDirectDependenciesFromSelf()) {
                    String target = dependency.getTargetClass().getBaseComponentType().getName();
                    if (target.startsWith(FACTORY) && !this.own.contains(target) && !inCore(target)) {
                        events.add(SimpleConditionEvent.violated(dependency,
                                dependency.getDescription() + ", which is in neither this module nor core"));
                    }
                }
            }
        };
    }
}
