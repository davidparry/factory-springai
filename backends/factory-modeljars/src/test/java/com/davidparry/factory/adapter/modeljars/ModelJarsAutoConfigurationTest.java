package com.davidparry.factory.adapter.modeljars;

import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static com.davidparry.factory.adapter.modeljars.ModelJarsSupportTest.SMALLEST;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

/** {@link ModelJarsAutoConfiguration}: the provider's support whenever the module is packaged, loading nothing. */
class ModelJarsAutoConfigurationTest {

    private final ApplicationContextRunner contexts = new ApplicationContextRunner()
        .withConfiguration(AutoConfigurations.of(ModelJarsAutoConfiguration.class));

    @Test
    void theSupportIsBuiltWithNoBackendChosenAndReadsTheMarkersOnTheClasspath() {
        this.contexts.run(context -> {
            assertThat(context).hasSingleBean(ModelJarsSupport.class);
            ModelJarsSupport support = context.getBean(ModelJarsSupport.class);
            assertThat(support.chatModel()).get().isInstanceOf(ModelJarsChatModel.class);
            assertThat(support.limitsSource().orElseThrow().discover(SMALLEST)).isPresent();
            assertThat(context.getBean(ModelJarsProperties.class).getCallsPerModel()).isEqualTo(1);
        });
    }

    @Test
    void closingTheContextShutsTheModelsDown() {
        AtomicReference<ChatModel> model = new AtomicReference<>();

        this.contexts.run(context -> model.set(context.getBean(ModelJarsSupport.class).chatModel().orElseThrow()));

        assertThatIllegalStateException()
            .isThrownBy(() -> model.get()
                .call(new Prompt("REQ-1", ModelJarsChatOptions.builder().model(SMALLEST).numCtx(4096).build())))
            .withMessageContaining("modeljars has shut down");
    }

    @Test
    void callsPerModelBelowOneIsRefused() {
        this.contexts.withPropertyValues("factory.modeljars.calls-per-model=0")
            .run(context -> assertThat(context).hasFailed()
                .getFailure()
                .rootCause()
                .hasMessage("factory.modeljars.calls-per-model is 0; set 1 or more"));
    }

    @Test
    void callsPerModelIsBound() {
        this.contexts.withPropertyValues("factory.modeljars.calls-per-model=2")
            .run(context -> assertThat(context.getBean(ModelJarsProperties.class).getCallsPerModel()).isEqualTo(2));
    }
}
