package com.davidparry.factory.arch;

import java.util.List;
import java.util.Optional;

import com.tngtech.archunit.core.domain.Dependency;
import com.tngtech.archunit.core.domain.JavaAnnotation;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaPackage;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import org.springframework.modulith.ApplicationModule;
import org.springframework.modulith.core.ApplicationModules;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;

/**
 * Spring Modulith's model of the domain: each direct sub-package of {@code domain} is one application
 * module, named by the {@code @ApplicationModule} on its package-info. The rules that hold code to the
 * modules are built from a package root or a model, so DomainModuleRulesTest can point them at fixtures.
 */
final class DomainModules {

    static final String DOMAIN = "com.davidparry.factory.domain";

    static final ApplicationModules MODEL = ApplicationModules.of(DOMAIN, new ImportOption.DoNotIncludeTests());

    private DomainModules() {
    }

    /** Every class under {@code root} sits in a direct sub-package that declares its module and dependencies. */
    static ArchRule classesBelongToADeclaredModule(String root) {
        return classes()
                .that()
                .resideInAPackage(root + "..")
                .and()
                .doNotHaveSimpleName("package-info")
                .should(sitInADeclaredModule(root))
                .because("Spring Modulith lets a package that declares no allowedDependencies depend on any module");
    }

    /** Code outside {@code root} uses only the types each of its modules exposes. */
    static ArchRule outsideCodeUsesOnlyExposedTypes(ApplicationModules modules, String root) {
        return classes()
                .that()
                .resideOutsideOfPackage(root + "..")
                .should(useOnlyExposedTypesOf(modules))
                .because("a module's sub-packages are its own, so adapters and configuration use what it exposes");
    }

    private static ArchCondition<JavaClass> sitInADeclaredModule(String root) {
        return new ArchCondition<>("sit in a direct sub-package of " + root
                + " whose @ApplicationModule declares an id and allowedDependencies") {

            @Override
            public void check(JavaClass item, ConditionEvents events) {
                JavaPackage module = item.getPackage();
                if (module.getName().equals(root)) {
                    events.add(SimpleConditionEvent.violated(item,
                            item.getName() + " sits in " + root + " itself, outside every module"));
                    return;
                }
                while (module.getParent().filter(parent -> !parent.getName().equals(root)).isPresent()) {
                    module = module.getParent().get();
                }
                Optional<JavaAnnotation<JavaPackage>> declaration =
                        module.tryGetAnnotationOfType(ApplicationModule.class.getName());
                if (declaration.isEmpty()) {
                    events.add(SimpleConditionEvent.violated(item, item.getName() + " sits in " + module.getName()
                            + ", whose package-info declares no @ApplicationModule"));
                    return;
                }
                for (String property : List.of("id", "allowedDependencies")) {
                    if (!declaration.get().hasExplicitlyDeclaredProperty(property)) {
                        events.add(SimpleConditionEvent.violated(item, item.getName() + " sits in "
                                + module.getName() + ", whose @ApplicationModule declares no " + property));
                    }
                }
            }
        };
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
}
