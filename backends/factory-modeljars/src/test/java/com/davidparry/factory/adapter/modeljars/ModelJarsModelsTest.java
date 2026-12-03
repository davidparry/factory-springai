package com.davidparry.factory.adapter.modeljars;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import com.integrallis.models.runtime.chat.ChatTemplate;
import io.micrometer.observation.ObservationRegistry;
import org.junit.jupiter.api.Test;
import org.modeljars.ModelJarRegistry;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;

import com.embabel.agent.spi.support.springai.SpringAiLlmService;
import com.embabel.common.ai.model.LlmOptions;
import com.embabel.common.ai.model.PricingModel;

import com.davidparry.factory.adapter.llm.ModelProvider;
import com.davidparry.factory.adapter.llm.ModelSettings;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.assertThatNoException;

class ModelJarsModelsTest {

    /** The smallest marker, which the module packages for wiring checks; its weights never download here. */
    static final String SMALLEST = "org.modeljars.huggingface:ggml-org.qwen3-0.6b-gguf.q4_0:3.0.0-q4_0.1";

    private static final String WHERE = "factory.models.decision";

    private final List<String> missingFlags = new ArrayList<>();

    private final AtomicInteger closed = new AtomicInteger();

    private final ModelJarsChatModel model = new ModelJarsChatModel(
            (coordinate, window) -> new ModelJarsChatModel.Opened(new FakeModel(), ChatTemplate.CHATML_NO_THINK,
                    Set.of("chat"), this.closed::incrementAndGet),
            ObservationRegistry.NOOP, 1);

    private final ModelJarsModels models = new ModelJarsModels(this.model, ModelJarsCatalog.fromClasspath(),
            () -> this.missingFlags);

    @Test
    void itBuildsAServiceNamedByTheMarkerOnTheOneChatModel() {
        SpringAiLlmService service = (SpringAiLlmService) this.models.build(settings(SMALLEST, 4096, null),
                PricingModel.getALL_YOU_CAN_EAT());

        assertThat(this.models.provider()).isEqualTo(ModelProvider.MODELJARS);
        assertThat(service.getName()).isEqualTo(SMALLEST);
        assertThat(service.getProvider()).isEqualTo("modeljars");
        assertThat(service.getChatModel()).isSameAs(this.model);
        assertThat(service.getPricingModel()).isEqualTo(PricingModel.getALL_YOU_CAN_EAT());
    }

    @Test
    void optionsNameTheMarkerAndCarryTheWindowSeedAndThink() {
        ModelSettings settings = new ModelSettings(ModelProvider.MODELJARS, SMALLEST, null, null, null, 42, null,
                null, 4096, false, null, null, null);

        ChatOptions options = new ModelJarsModels.Converter(settings).convertOptions(
                LlmOptions.withModel(SMALLEST).withTemperature(0.2).withTopK(40).withMaxTokens(1024), SMALLEST);

        assertThat(options).isInstanceOfSatisfying(ModelJarsChatOptions.class, own -> {
            assertThat(own.getModel()).isEqualTo(SMALLEST);
            assertThat(own.getTemperature()).isEqualTo(0.2);
            assertThat(own.getTopK()).isEqualTo(40);
            assertThat(own.getMaxTokens()).isEqualTo(1024);
            assertThat(own.getNumCtx()).isEqualTo(4096);
            assertThat(own.getSeed()).isEqualTo(42);
            assertThat(own.getThink()).isFalse();
        });
    }

    @Test
    void aPackagedMarkerWithAWindowIsServableWithOrWithoutThink() {
        assertThatNoException().isThrownBy(() -> this.models.check(settings(SMALLEST, 4096, null), WHERE));
        assertThatNoException().isThrownBy(() -> this.models.check(settings(SMALLEST, 4096, true), WHERE));
    }

    @Test
    void anAliasAnotherVersionOrANameWithoutAMarkerIsRefused() {
        for (String name : List.of("qwen3_0_6b_q4_0",
                "org.modeljars.huggingface:ggml-org.qwen3-0.6b-gguf.q4_0:3.0.0-q4_0.0",
                "qwen3:4b-instruct-2507-q4_K_M")) {
            assertThatIllegalStateException().isThrownBy(() -> this.models.check(settings(name, 4096, null), WHERE))
                .withMessage("factory.models.decision names no ModelJars marker on the classpath; name a packaged "
                        + "marker by its full Maven coordinate, group:artifact:version");
        }
    }

    @Test
    void aModelWithoutAWindowIsRefused() {
        assertThatIllegalStateException().isThrownBy(() -> this.models.check(settings(SMALLEST, null, null), WHERE))
            .withMessage("factory.models.decision sets no num-ctx; set the window modeljars opens it with, which "
                    + "sizes its KV cache");
    }

    @Test
    void thinkOnAModelWhoseTemplateCannotSwitchIsRefused() {
        ModelJarsModels llama = new ModelJarsModels(this.model,
                new ModelJarsCatalog(ModelJarRegistry.fromClasspath(), marker -> List.of("llama3")), List::of);

        assertThatIllegalStateException().isThrownBy(() -> llama.check(settings(SMALLEST, 4096, true), WHERE))
            .withMessage("factory.models.decision sets think to true, but it has no chat template both with and "
                    + "without its thinking block; leave it unset");
        assertThatNoException().isThrownBy(() -> llama.check(settings(SMALLEST, 4096, null), WHERE));
    }

    @Test
    void aJvmStartedWithoutTheVectorApiOrNativeAccessIsRefusedNamingTheFlags() {
        this.missingFlags.addAll(ModelJarsFailures.JVM_FLAGS);

        assertThatIllegalStateException().isThrownBy(() -> this.models.check(settings(SMALLEST, 4096, null), WHERE))
            .withMessage("factory.models.decision is on modeljars, which runs it inside this JVM, but the JVM started "
                    + "without --add-modules=jdk.incubator.vector and --enable-native-access=ALL-UNNAMED; start java "
                    + "with --add-modules=jdk.incubator.vector --enable-native-access=ALL-UNNAMED, or set "
                    + "JDK_JAVA_OPTIONS to them");
    }

    @Test
    void closingClosesTheModelsItOpened() {
        this.model.call(new Prompt("REQ-1", ModelJarsChatOptions.builder().model(SMALLEST).numCtx(4096).build()));

        this.models.close();

        assertThat(this.closed).hasValue(1);
    }

    static ModelSettings settings(String model, Integer numCtx, Boolean think) {
        return new ModelSettings(ModelProvider.MODELJARS, model, null, null, null, null, null, null, numCtx, think,
                null, null, null);
    }
}
