package com.davidparry.factory.live;

import java.util.concurrent.TimeUnit;

import com.embabel.agent.api.common.ExecutingOperationContext;
import com.embabel.common.textio.template.TemplateRenderer;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.observation.ChatModelObservationDocumentation;
import org.springframework.ai.chat.observation.DefaultChatModelObservationConvention;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import com.davidparry.factory.adapter.llm.ModelCooldowns;
import com.davidparry.factory.adapter.pass.AgentPacks;
import com.davidparry.factory.adapter.pass.StepFailures;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.design.ComponentDraft;
import com.davidparry.factory.testsupport.LocalOllama;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

/**
 * A design model the local runtime has never pulled is put aside on Ollama's real 404, the answer a
 * script can only imitate, so the role's next model answers the next call. In a run that next call
 * is the step's retry.
 *
 * <p>Opt-in with {@code mvn verify -Pollama}, with the fallback pulled; pick another with
 * {@code -Dlive.design.model}. The judge is not called.
 */
@SpringBootTest
@Timeout(value = 5, unit = TimeUnit.MINUTES)
class DesignFallbackOllamaIT {

    private static final Logger log = LoggerFactory.getLogger(DesignFallbackOllamaIT.class);

    private static final String MISSING_MODEL = "factory-never-pulled:1b-q4_K_M";

    private static final String FALLBACK_MODEL = System.getProperty("live.design.model",
            "qwen3.6:35b-a3b-coding-mtp-q4_K_M");

    private static final LocalOllama OLLAMA = LocalOllama.fromEnvironment();

    private static final String STORY = """
            REQ-1: Refund a card payment

            Acceptance criteria
            AC-1: Given a settled card payment, when the agent refunds it, the payment status becomes REFUNDED.
            AC-2: Every refund writes an audit record with the agent id, the amount and the time.
            """;

    @Autowired
    private ObjectProvider<ExecutingOperationContext> contexts;

    @Autowired
    private AgentPacks packs;

    @Autowired
    private TemplateRenderer templates;

    @Autowired
    private ModelCooldowns cooldowns;

    @Autowired
    private MeterRegistry meters;

    @BeforeAll
    static void theFallbackIsPulled() {
        OLLAMA.requirePulled(FALLBACK_MODEL);
    }

    @DynamicPropertySource
    static void designOnAModelOllamaHasNotPulled(DynamicPropertyRegistry registry) {
        registry.add("spring.ai.ollama.base-url", OLLAMA::baseUrl);
        registry.add("factory.models.design.provider", () -> "ollama");
        registry.add("factory.models.design.model", () -> MISSING_MODEL);
        registry.add("factory.models.design.effort", () -> "");
        registry.add("factory.models.design.max-tokens", () -> 4096);
        registry.add("factory.models.design.num-ctx", () -> 32768);
        registry.add("factory.models.design.prompt-cache", () -> "");
        registry.add("factory.models.design.max-prompt-tokens", () -> "");
        registry.add("factory.models.design.fallbacks[0].provider", () -> "ollama");
        registry.add("factory.models.design.fallbacks[0].model", () -> FALLBACK_MODEL);
        registry.add("factory.models.design.fallbacks[0].max-tokens", () -> 4096);
        registry.add("factory.models.design.fallbacks[0].num-ctx", () -> 32768);
        registry.add("factory.models.design.fallbacks[0].think", () -> false);
    }

    @Test
    void theMissingModelIsPutAsideAndTheNextCallGoesToTheFallback() {
        LiveSteps steps = new LiveSteps(this.contexts, this.packs, this.templates);
        long fallbackCallsBefore = modelCalls(FALLBACK_MODEL);

        Throwable missing = catchThrowable(() -> steps.ask(AgentId.DESIGN_COMPONENTS, ComponentDraft.class, STORY,
                null));

        assertThat(missing).as("Ollama refuses the model it has not pulled").isNotNull();
        StepFailure failure = StepFailures.classify(missing);
        assertThat(failure).as(String.valueOf(missing)).isInstanceOf(StepFailure.Fatal.class);
        assertThat(failure.reason()).isEqualTo(ReasonCode.NOT_FOUND.code());
        assertThat(this.cooldowns.cooling(MISSING_MODEL)).as("the 404 puts the missing model aside").isTrue();

        ComponentDraft draft = steps.ask(AgentId.DESIGN_COMPONENTS, ComponentDraft.class, STORY, null);

        log.info("design.components moved from {} to {}, which drafted {}", MISSING_MODEL, FALLBACK_MODEL,
                draft.names());
        assertThat(draft.names()).isNotEmpty();
        assertThat(modelCalls(FALLBACK_MODEL) - fallbackCallsBefore).as("Spring AI timed the fallback's real call")
                .isEqualTo(1);
    }

    private long modelCalls(String model) {
        return this.meters.find(DefaultChatModelObservationConvention.DEFAULT_NAME)
                .tag(ChatModelObservationDocumentation.LowCardinalityKeyNames.REQUEST_MODEL.asString(), model)
                .timers()
                .stream()
                .mapToLong(Timer::count)
                .sum();
    }
}
