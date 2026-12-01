package com.davidparry.factory.adapter.modeljars;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.core.io.DefaultResourceLoader;

import com.davidparry.factory.adapter.llm.ModelProfiles;
import com.davidparry.factory.adapter.llm.ModelRoleCatalog;
import com.davidparry.factory.domain.run.ScreenModel;

import static com.davidparry.factory.adapter.modeljars.ModelJarsSupportTest.SMALLEST;
import static com.davidparry.factory.adapter.modeljars.ModelJarsSupportTest.SMALLEST_DIGEST;
import static com.davidparry.factory.adapter.modeljars.ModelJarsSupportTest.profile;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;

/** {@link ModelJarsScreenAutoConfiguration}: the screen's model only when the screen's backend is modeljars. */
class ModelJarsScreenAutoConfigurationTest {

    private final ApplicationContextRunner contexts = new ApplicationContextRunner()
        .withConfiguration(AutoConfigurations.of(ModelJarsScreenAutoConfiguration.class))
        .withBean(ModelProfiles.class, () -> new ModelProfiles(Map.of(SMALLEST, profile(SMALLEST, SMALLEST_DIGEST, 8192))))
        .withBean(ModelRoleCatalog.class, () -> ModelJarsScreenModelTest.allowing(SMALLEST));

    @Test
    void anotherScreenBackendBuildsNothing() {
        this.contexts.run(context -> assertThat(context).hasNotFailed()
            .doesNotHaveBean(ScreenModel.class)
            .doesNotHaveBean(ModelJarsScreenProperties.class));
        this.contexts.withPropertyValues("factory.screen.backend=phrases")
            .run(context -> assertThat(context).hasNotFailed().doesNotHaveBean(ScreenModel.class));
    }

    @Test
    void aServableModelIsBuiltOnlyInAJvmWithTheFlagsInferenceNeeds() {
        this.contexts.withPropertyValues("factory.screen.backend=modeljars", "factory.screen.model=" + SMALLEST)
            .run(context -> {
                if (ModelJarsSupport.missingJvmFlags().isEmpty()) {
                    assertThat(context).hasSingleBean(ModelJarsScreenModel.class);
                }
                else {
                    assertThat(context).hasFailed()
                        .getFailure()
                        .rootCause()
                        .hasMessageContaining("which modeljars runs inside this JVM, but the JVM started without");
                }
            });
    }

    @Test
    void aModelWithoutAMarkerStopsStartup() {
        this.contexts.withPropertyValues("factory.screen.backend=modeljars", "factory.screen.model=qwen3:8b")
            .run(context -> assertThat(context).hasFailed()
                .getFailure()
                .rootCause()
                .hasMessageStartingWith("factory.screen.model is 'qwen3:8b', which names no ModelJars marker"));
    }

    @Test
    void aWindowTooSmallStopsStartup() {
        this.contexts.withPropertyValues("factory.screen.backend=modeljars", "factory.screen.num-ctx=2048")
            .run(context -> assertThat(context).hasFailed()
                .getFailure()
                .rootCause()
                .hasMessageStartingWith("factory.screen.num-ctx is 2048; set 8192 or more"));
    }

    @Test
    void theDefaultModelIsServableWithTheShippedProfiles() {
        String model = new ModelJarsScreenProperties().getModel();
        ModelProfiles shipped = ModelProfiles.load(new DefaultResourceLoader().getResource(ModelProfiles.SEEDS),
                Map.of());

        assertThat(model).isEqualTo("org.modeljars.huggingface:qwen.qwen3-8b-gguf.q4_k_m:3.0.0-q4_k_m.3");
        assertThatNoException().isThrownBy(() -> ModelJarsScreenModel.requireServable(model,
                ModelJarsCatalog.fromClasspath(), shipped, ModelJarsScreenModelTest.allowing(model), List.of()));
    }
}
