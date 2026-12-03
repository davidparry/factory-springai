package com.davidparry.factory.adapter.modeljars;

import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import com.embabel.agent.spi.support.springai.SpringAiLlmService;
import com.embabel.common.ai.model.PricingModel;

import com.davidparry.factory.adapter.llm.ModelProvider;

import static com.davidparry.factory.adapter.modeljars.ModelJarsModelsTest.SMALLEST;
import static com.davidparry.factory.adapter.modeljars.ModelJarsModelsTest.settings;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

/** {@link ModelJarsAutoConfiguration}: the provider's models whenever the module is packaged, loading nothing. */
class ModelJarsAutoConfigurationTest {

    private final ApplicationContextRunner contexts = new ApplicationContextRunner()
        .withConfiguration(AutoConfigurations.of(ModelJarsAutoConfiguration.class));

    @Test
    void theModelsAreBuiltWithNoBackendChosen() {
        this.contexts.run(context -> {
            assertThat(context).hasSingleBean(ModelJarsModels.class);
            assertThat(context.getBean(ModelJarsModels.class).provider()).isEqualTo(ModelProvider.MODELJARS);
            assertThat(context.getBean(ModelJarsProperties.class).getCallsPerModel()).isEqualTo(1);
        });
    }

    @Test
    void closingTheContextShutsTheModelsDown() {
        AtomicReference<ChatModel> model = new AtomicReference<>();

        this.contexts.run(context -> model.set(((SpringAiLlmService) context.getBean(ModelJarsModels.class)
            .build(settings(SMALLEST, 4096, null), PricingModel.getALL_YOU_CAN_EAT())).getChatModel()));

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
