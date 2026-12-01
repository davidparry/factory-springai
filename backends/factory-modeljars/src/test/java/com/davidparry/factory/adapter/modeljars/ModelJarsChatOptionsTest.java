package com.davidparry.factory.adapter.modeljars;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.model.tool.DefaultToolCallingChatOptions;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;

import static com.davidparry.factory.adapter.modeljars.ModelJarsChatModelTest.QWEN;
import static org.assertj.core.api.Assertions.assertThat;

class ModelJarsChatOptionsTest {

    private static final ToolCallback LOOKUP = new ToolCallback() {

        @Override
        public ToolDefinition getToolDefinition() {
            return ToolDefinition.builder().name("lookup").description("Finds a requirement").inputSchema("{}").build();
        }

        @Override
        public String call(String toolInput) {
            return "REQ-1";
        }
    };

    @Test
    void aCopyKeepsEveryValueAndEqualsItsOriginal() {
        ModelJarsChatOptions options = ModelJarsChatOptions.builder()
            .model(QWEN)
            .maxTokens(64)
            .temperature(0.0)
            .topP(0.9)
            .topK(20)
            .stopSequences(List.of("###"))
            .frequencyPenalty(0.1)
            .presencePenalty(0.2)
            .toolCallbacks(List.of(LOOKUP))
            .toolContext(Map.of("agent", "readiness"))
            .numCtx(16384)
            .seed(7)
            .think(false)
            .build();

        ModelJarsChatOptions copy = options.mutate().build();

        assertThat(copy).isEqualTo(options).hasSameHashCodeAs(options);
        assertThat(copy.getNumCtx()).isEqualTo(16384);
        assertThat(copy.getSeed()).isEqualTo(7);
        assertThat(copy.getThink()).isFalse();
        assertThat(copy.getToolCallbacks()).containsExactly(LOOKUP);
        assertThat(copy.getToolContext()).containsEntry("agent", "readiness");
        assertThat(copy.getStopSequences()).containsExactly("###");
    }

    @Test
    void combiningTakesEachValueTheOtherSetsAndKeepsTheRest() {
        ModelJarsChatOptions merged = ModelJarsChatOptions.builder()
            .model("org.modeljars.huggingface:other:1")
            .numCtx(8192)
            .seed(1)
            .think(true)
            .combineWith(ModelJarsChatOptions.builder().model(QWEN).numCtx(16384))
            .build();
        ModelJarsChatOptions overridden = ModelJarsChatOptions.builder()
            .seed(1)
            .think(true)
            .combineWith(ModelJarsChatOptions.builder().seed(2).think(false))
            .build();
        ModelJarsChatOptions withPortable = ModelJarsChatOptions.builder()
            .numCtx(8192)
            .combineWith(ChatOptions.builder().temperature(0.0))
            .build();

        assertThat(merged.getModel()).isEqualTo(QWEN);
        assertThat(merged.getNumCtx()).isEqualTo(16384);
        assertThat(merged.getSeed()).isEqualTo(1);
        assertThat(merged.getThink()).isTrue();
        assertThat(overridden.getSeed()).isEqualTo(2);
        assertThat(overridden.getThink()).isFalse();
        assertThat(withPortable.getNumCtx()).isEqualTo(8192);
        assertThat(withPortable.getTemperature()).isZero();
    }

    @Test
    void optionsThatDifferInTheirWindowSeedOrThinkAreNotEqual() {
        ModelJarsChatOptions options = ModelJarsChatOptions.builder().model(QWEN).numCtx(16384).seed(7).think(false)
            .build();

        assertThat(options).isNotEqualTo(options.mutate().numCtx(8192).build())
            .isNotEqualTo(options.mutate().seed(8).build())
            .isNotEqualTo(options.mutate().think(true).build())
            .isNotEqualTo(options.mutate().model("org.modeljars.huggingface:other:1").build())
            .isNotEqualTo(DefaultToolCallingChatOptions.builder().model(QWEN).build())
            .isNotEqualTo(null);
    }
}
