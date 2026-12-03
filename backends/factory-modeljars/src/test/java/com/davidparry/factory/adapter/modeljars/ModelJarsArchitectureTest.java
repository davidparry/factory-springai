package com.davidparry.factory.adapter.modeljars;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaMethodCall;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.junit.ArchTests;
import com.tngtech.archunit.lang.ArchRule;
import org.modeljars.ModelJarRegistry;
import org.modeljars.ModelJars;
import org.modeljars.ModelRagQualificationRegistry;
import org.modeljars.ModelToolQualificationRegistry;

import com.davidparry.factory.contract.ModuleArchitecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

@AnalyzeClasses(packages = "com.davidparry.factory", importOptions = ModuleArchitecture.ThisModuleOnly.class)
class ModelJarsArchitectureTest {

    @ArchTest
    static final ArchTests module = ArchTests.in(ModuleArchitecture.class);

    @ArchTest
    static final ArchRule onlyTheChatModelOpensModels = noClasses().that()
        .doNotBelongToAnyOf(ModelJarsChatModel.class, ModelJarsDecisions.class)
        .should().callMethodWhere(openAModel())
        .because("the chat model opens a model once for each window and the screen's decision service opens its one "
                + "decision runtime once; each makes its calls take turns and closes what it opened at shutdown, and "
                + "any other open would load the weights again outside both");

    @ArchTest
    static final ArchRule onlyTheCatalogReadsMarkers = noClasses().that().doNotBelongToAnyOf(ModelJarsCatalog.class)
        .should().dependOnClassesThat().belongToAnyOf(ModelJarRegistry.class, ModelRagQualificationRegistry.class,
                ModelToolQualificationRegistry.class)
        .because("a name is matched to its marker by its exact coordinate in one place, so no other lookup accepts an "
                + "alias or another version");

    private static DescribedPredicate<JavaMethodCall> openAModel() {
        return DescribedPredicate.describe("a ModelJars method that opens a model",
                call -> call.getTargetOwner().isEquivalentTo(ModelJars.class) && call.getName().startsWith("open"));
    }
}
