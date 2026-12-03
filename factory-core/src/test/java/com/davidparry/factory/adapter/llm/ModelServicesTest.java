package com.davidparry.factory.adapter.llm;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.embabel.agent.spi.LlmService;
import com.embabel.agent.spi.support.springai.SpringAiLlmService;
import com.embabel.common.ai.model.DefaultOptionsConverter;
import com.embabel.common.ai.model.LlmOptions;
import com.embabel.common.ai.model.PricingModel;

import com.davidparry.factory.domain.agent.ModelRole;
import com.davidparry.factory.testsupport.ScriptedChatModel;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.assertThatNoException;

class ModelServicesTest {

    private static final ModelSettings SAMPLED = new ModelSettings(ModelProvider.OLLAMA, "qwen3:8b", 0.3, 0.9, 40,
            null, 2048, null, 8192, null, null, null, null);

    private final ModelServices services = new ModelServices(List.of(new Fixed(ModelProvider.OLLAMA)),
            Map.of("qwen3:8b", new ModelPrices(new BigDecimal("0.10"), new BigDecimal("0.20"))));

    @Test
    void twoBeansForOneProviderAreRefused() {
        assertThatIllegalStateException()
                .isThrownBy(() -> new ModelServices(List.of(new Fixed(ModelProvider.OLLAMA), new Fixed(ModelProvider.OLLAMA)),
                        Map.of()))
                .withMessage("Two beans build models for OLLAMA");
    }

    @Test
    void aModelIsBuiltOnceForItsSettings() {
        LlmService<?> built = this.services.service(SAMPLED);

        assertThat(this.services.service(SAMPLED)).isSameAs(built);
        assertThat(built.getName()).isEqualTo("qwen3:8b");
    }

    @Test
    void aModelOnAProviderWithNoBeanIsRefused() {
        assertThatIllegalStateException()
                .isThrownBy(() -> this.services.service(ModelSettings.of(ModelProvider.OPENAI, "gpt-5.5")))
                .withMessage("Model gpt-5.5 is on openai, which is not configured here; configure the provider or pick "
                        + "another model");
    }

    @Test
    void aBudgetedModelNeedsItsPrices() {
        assertThatNoException().isThrownBy(() -> this.services.requirePriced(Set.of("qwen3:8b")));
        assertThatIllegalStateException().isThrownBy(() -> this.services.requirePriced(Set.of("qwen3:8b", "gpt-5.5")))
                .withMessage("A spend budget on gpt-5.5 needs its prices: set factory.models.prices.[gpt-5.5]");
    }

    @Test
    void aDesignStepSamplesWithTopPAndTopKAndTheJudgeWithoutThem() {
        LlmOptions design = this.services.options(SAMPLED, ModelRole.DESIGN);
        LlmOptions judge = this.services.options(SAMPLED, ModelRole.DECISION);

        assertThat(design.getTopP()).isEqualTo(0.9);
        assertThat(design.getTopK()).isEqualTo(40);
        assertThat(design.getMaxTokens()).isEqualTo(2048);
        assertThat(judge.getTopP()).isNull();
        assertThat(judge.getTopK()).isNull();
    }

    @Test
    void anUnpricedModelIsCountedAsFree() {
        LlmService<?> free = this.services.service(ModelSettings.of(ModelProvider.OLLAMA, "llama4"));

        assertThat(free.getPricingModel()).isEqualTo(PricingModel.getALL_YOU_CAN_EAT());
    }

    /** A provider whose models answer from a script. */
    private record Fixed(ModelProvider provider) implements ProviderModels {

        @Override
        public LlmService<?> build(ModelSettings settings, PricingModel pricing) {
            return new SpringAiLlmService(settings.model(), provider().name(), ScriptedChatModel.scripted(),
                    DefaultOptionsConverter.INSTANCE, null, List.of(), pricing);
        }
    }
}
