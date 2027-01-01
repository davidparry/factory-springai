package com.davidparry.factory.live;

import java.util.concurrent.TimeUnit;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.observation.ChatModelObservationDocumentation;
import org.springframework.ai.chat.observation.DefaultChatModelObservationConvention;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import com.davidparry.factory.adapter.llm.ModelLimitsVerifier;
import com.davidparry.factory.domain.agent.AgentCatalog;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.ModelRole;
import com.davidparry.factory.domain.design.ComponentBrief;
import com.davidparry.factory.domain.design.ComponentDraft;
import com.davidparry.factory.observability.AppMeters;
import com.davidparry.factory.testsupport.LocalOllama;
import com.davidparry.factory.testsupport.Sessions;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * A design model the local runtime has never pulled hands the call to the next model in its
 * category, on real Ollama calls: the 404 a script can only imitate.
 *
 * <p>Opt-in with {@code mvn verify -Pollama}, with the fallback pulled; pick another with
 * {@code -Dlive.design.model}. The limits check runs as it does on the local profile: it reports
 * the missing model as missing and lets its call through, and the 404 hands the call on. The judge
 * is not called.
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
    private AgentCatalog catalog;

    @Autowired
    private MeterRegistry meters;

    @Autowired
    private ModelLimitsVerifier limits;

    @BeforeAll
    static void theFallbackIsPulled() {
        OLLAMA.requirePulled(FALLBACK_MODEL);
    }

    @DynamicPropertySource
    static void designOnAModelOllamaHasNotPulled(DynamicPropertyRegistry registry) {
        registry.add("spring.ai.ollama.base-url", OLLAMA::baseUrl);
        registry.add("factory.models.allowed",
                () -> "qwen3:8b-q4_K_M," + MISSING_MODEL + "," + FALLBACK_MODEL);
        registry.add("factory.models.profiles.[" + MISSING_MODEL + "].context-window", () -> 32768);
        registry.add("factory.models.profiles.[" + MISSING_MODEL + "].max-output-tokens", () -> 8192);
        registry.add("factory.models.profiles.[" + MISSING_MODEL + "].digest", () -> "sha256:" + "0".repeat(64));
        registry.add("factory.models.design.provider", () -> "ollama");
        registry.add("factory.models.design.model", () -> MISSING_MODEL);
        registry.add("factory.models.design.effort", () -> "");
        registry.add("factory.models.design.max-tokens", () -> 4096);
        registry.add("factory.models.design.fallbacks[0].provider", () -> "ollama");
        registry.add("factory.models.design.fallbacks[0].model", () -> FALLBACK_MODEL);
        registry.add("factory.models.design.fallbacks[0].max-tokens", () -> 4096);
        registry.add("factory.models.review.provider", () -> "ollama");
        registry.add("factory.models.review.model", () -> MISSING_MODEL);
        registry.add("factory.models.review.effort", () -> "");
        registry.add("factory.models.review.max-tokens", () -> 4096);
        registry.add("factory.models.review.fallbacks[0].provider", () -> "ollama");
        registry.add("factory.models.review.fallbacks[0].model", () -> FALLBACK_MODEL);
        registry.add("factory.models.review.fallbacks[0].max-tokens", () -> 4096);
    }

    @Test
    void theMissingModelsCallIsAnsweredByTheFallback() {
        long fallbackCallsBefore = modelCalls(FALLBACK_MODEL);

        ComponentDraft draft = this.catalog
                .require(AgentId.DESIGN_COMPONENTS, ComponentBrief.class, ComponentDraft.class)
                .run(new ComponentBrief(STORY), Sessions.fresh());

        log.info("design.components fell back from {} to {}, which drafted {}", MISSING_MODEL, FALLBACK_MODEL,
                draft.names());
        assertThat(draft.names()).isNotEmpty();
        assertThat(routed(MISSING_MODEL, "failed-not-found")).as("Ollama answered 404 for the missing model")
                .isEqualTo(1);
        assertThat(routed(FALLBACK_MODEL, "served")).isEqualTo(1);
        assertThat(modelCalls(FALLBACK_MODEL) - fallbackCallsBefore).as("Spring AI timed the fallback's real call")
                .isEqualTo(1);
        assertThat(this.limits.check(ModelRole.DESIGN).status()).as("/api/show answered 404 too")
                .isEqualTo(ModelLimitsVerifier.Status.MISSING);
    }

    private double routed(String model, String outcome) {
        Counter counter = this.meters.find(AppMeters.MODEL_ROUTE)
                .tags("step", AgentId.DESIGN_COMPONENTS.value(), "model", model, "outcome", outcome)
                .counter();
        return counter == null ? 0 : counter.count();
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
