package com.davidparry.factory.adapter.modeljars;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.modeljars.fixture.OpensAModelBesideTheChatModel;
import com.davidparry.factory.adapter.modeljars.fixture.ReadsMarkersBesideTheCatalog;

import static org.assertj.core.api.Assertions.assertThat;

class ModelJarsArchitectureRulesTest {

    @Test
    void openingAModelBesideTheChatModelIsRefused() {
        JavaClasses module = new ClassFileImporter().importClasses(OpensAModelBesideTheChatModel.class);

        assertThat(ModelJarsArchitectureTest.onlyTheChatModelOpensModels.evaluate(module).getFailureReport()
            .getDetails())
            .singleElement()
            .satisfies(detail -> assertThat(detail).contains(OpensAModelBesideTheChatModel.class.getName())
                .contains("org.modeljars.ModelJars.openRuntime("));
    }

    @Test
    void readingMarkersBesideTheCatalogIsRefused() {
        JavaClasses module = new ClassFileImporter().importClasses(ReadsMarkersBesideTheCatalog.class);

        assertThat(ModelJarsArchitectureTest.onlyTheCatalogReadsMarkers.evaluate(module).getFailureReport()
            .getDetails())
            .isNotEmpty()
            .allSatisfy(detail -> assertThat(detail).contains(ReadsMarkersBesideTheCatalog.class.getName())
                .contains("org.modeljars.ModelJarRegistry"));
    }
}
