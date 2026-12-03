package com.davidparry.factory.adapter.modeljars;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import com.embabel.common.ai.decision.DecisionService;

import static com.davidparry.factory.adapter.modeljars.ModelJarsModelsTest.SMALLEST;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.assertThatNoException;

/** {@link ModelJarsScreenAutoConfiguration}: the screen's decision service only when the screen's backend is modeljars. */
class ModelJarsScreenAutoConfigurationTest {

    private final ApplicationContextRunner contexts = new ApplicationContextRunner()
        .withConfiguration(AutoConfigurations.of(ModelJarsScreenAutoConfiguration.class));

    @Test
    void anotherScreenBackendBuildsNothing() {
        this.contexts.run(context -> assertThat(context).hasNotFailed()
            .doesNotHaveBean(DecisionService.class)
            .doesNotHaveBean(ModelJarsScreenProperties.class));
        this.contexts.withPropertyValues("factory.screen.backend=phrases")
            .run(context -> assertThat(context).hasNotFailed().doesNotHaveBean(DecisionService.class));
    }

    @Test
    void aServableModelIsBuiltUnderItsNameOnlyInAJvmWithTheFlagsInferenceNeeds() {
        this.contexts.withPropertyValues("factory.screen.backend=modeljars", "factory.screen.model=" + SMALLEST)
            .run(context -> {
                if (ModelJarsFailures.missingJvmFlags().isEmpty()) {
                    assertThat(context).hasSingleBean(ModelJarsDecisions.class);
                    assertThat(context.getBean(ModelJarsDecisions.NAME)).isInstanceOf(ModelJarsDecisions.class);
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
    void theDefaultModelHasAMarkerOnTheClasspath() {
        ModelJarsScreenProperties properties = new ModelJarsScreenProperties();

        assertThat(properties.getModel()).isEqualTo("org.modeljars.huggingface:qwen.qwen3-8b-gguf.q4_k_m:3.0.0-q4_k_m.3");
        assertThat(properties.window()).isEqualTo(ModelJarsScreenProperties.MIN_WINDOW);
        assertThatNoException().isThrownBy(() -> ModelJarsScreenAutoConfiguration.requireServable(
                properties.getModel(), ModelJarsCatalog.fromClasspath(), List.of()));
    }

    @Test
    void aModelInAJvmWithoutTheFlagsIsRefusedNamingThem() {
        assertThatIllegalStateException().isThrownBy(() -> ModelJarsScreenAutoConfiguration.requireServable(SMALLEST,
                ModelJarsCatalog.fromClasspath(), List.of("--enable-native-access=ALL-UNNAMED")))
            .withMessage("factory.screen.model is '%s', which modeljars runs inside this JVM, but the JVM started "
                    + "without --enable-native-access=ALL-UNNAMED; start java with "
                    + "--add-modules=jdk.incubator.vector --enable-native-access=ALL-UNNAMED, or set "
                    + "JDK_JAVA_OPTIONS to them", SMALLEST);
    }
}
