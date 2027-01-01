package com.davidparry.factory.live;

import java.util.List;
import java.util.concurrent.TimeUnit;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.ai.chat.observation.ChatModelObservationDocumentation;
import org.springframework.ai.chat.observation.DefaultChatModelObservationConvention;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import com.davidparry.factory.adapter.llm.ModelLimitsException;
import com.davidparry.factory.adapter.llm.ModelLimitsVerifier;
import com.davidparry.factory.domain.agent.AgentCatalog;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.StepFailureException;
import com.davidparry.factory.domain.design.ComponentBrief;
import com.davidparry.factory.domain.design.ComponentDraft;
import com.davidparry.factory.domain.readiness.ReadinessVerdict;
import com.davidparry.factory.domain.readiness.RequirementsDocument;
import com.davidparry.factory.observability.AppMeters;
import com.davidparry.factory.testsupport.LocalOllama;
import com.davidparry.factory.testsupport.ModelLimitsHealth;
import com.davidparry.factory.testsupport.Sessions;
import com.davidparry.factory.testsupport.Unreachable;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * A profile that claims a larger window than its local model serves disables the model, on what
 * Ollama itself reports: the judge's call is refused before a prompt is sent, design passes over
 * its fallback, and {@code /actuator/health} is out of service while a category's own model is
 * disabled. Anthropic is pointed at a port nothing listens on, so design's own model fails as
 * unreachable and no key leaves the machine. No model is called.
 *
 * <p>Opt-in with {@code mvn verify -Pollama}, with both models pulled; pick others with
 * {@code -Dlive.decision.model} and {@code -Dlive.design.model}.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("local")
@Timeout(value = 2, unit = TimeUnit.MINUTES)
class DisabledModelOllamaIT {

    private static final String DECISION_MODEL = System.getProperty("live.decision.model", "qwen3.6:35b-a3b-nvfp4");

    private static final String DESIGN_FALLBACK = System.getProperty("live.design.model",
            "qwen3.6:35b-a3b-coding-mtp-q4_K_M");

    private static final String CLAUDE = "claude-sonnet-5-5";

    /** Far beyond any local model's context length. */
    private static final int CLAIMED_WINDOW = 4_194_304;

    private static final LocalOllama OLLAMA = LocalOllama.fromEnvironment();

    private static final String UNREACHABLE = Unreachable.baseUrl();

    private static final String STORY = """
            REQ-1: Refund a card payment

            Acceptance criteria
            AC-1: Given a settled card payment, when the agent refunds it, the payment status becomes REFUNDED.
            """;

    @LocalServerPort
    private int port;

    @Autowired
    private AgentCatalog catalog;

    @Autowired
    private ModelLimitsVerifier limits;

    @Autowired
    private MeterRegistry meters;

    @BeforeAll
    static void bothModelsArePulled() {
        OLLAMA.requirePulled(DECISION_MODEL, DESIGN_FALLBACK);
    }

    @DynamicPropertySource
    static void profilesClaimingMoreThanOllamaServes(DynamicPropertyRegistry registry) {
        registry.add("spring.ai.ollama.base-url", OLLAMA::baseUrl);
        registry.add("spring.ai.anthropic.base-url", () -> UNREACHABLE);
        registry.add("factory.models.allowed", () -> CLAUDE + "," + DECISION_MODEL + "," + DESIGN_FALLBACK);
        registry.add("factory.models.decision.model", () -> DECISION_MODEL);
        registry.add("factory.models.design.fallbacks[0].provider", () -> "ollama");
        registry.add("factory.models.design.fallbacks[0].model", () -> DESIGN_FALLBACK);
        registry.add("factory.models.design.fallbacks[0].max-tokens", () -> 4096);
        registry.add("factory.models.review.fallbacks[0].provider", () -> "ollama");
        registry.add("factory.models.review.fallbacks[0].model", () -> DESIGN_FALLBACK);
        registry.add("factory.models.review.fallbacks[0].max-tokens", () -> 4096);
        for (String model : List.of(DECISION_MODEL, DESIGN_FALLBACK)) {
            registry.add("factory.models.profiles.[" + model + "].context-window", () -> CLAIMED_WINDOW);
            registry.add("factory.models.profiles.[" + model + "].num-ctx", () -> CLAIMED_WINDOW);
        }
    }

    @Test
    void bothModelsAreDisabledOnTheWindowOllamaReports() {
        List<ModelLimitsVerifier.RoleLimits> checked = this.limits.checkAll();

        assertThat(checked).extracting(ModelLimitsVerifier.RoleLimits::model).contains(DECISION_MODEL,
                DESIGN_FALLBACK);
        assertThat(checked).filteredOn(limits -> !limits.model().equals(CLAUDE)).allSatisfy(limits -> {
            assertThat(limits.status()).as(limits.model()).isEqualTo(ModelLimitsVerifier.Status.DISABLED);
            assertThat(limits.detail()).startsWith("is profiled with a " + CLAIMED_WINDOW + "-token window but serves ");
        });
    }

    @Test
    void theJudgeIsRefusedBeforeAPromptIsSent() {
        double refusedBefore = routed(AgentId.READINESS, DECISION_MODEL, "skipped-disabled");

        assertThatThrownBy(() -> this.catalog
                .require(AgentId.READINESS, RequirementsDocument.class, ReadinessVerdict.class)
                .run(new RequirementsDocument(STORY), Sessions.fresh()))
                .isInstanceOfSatisfying(ModelLimitsException.class,
                        refused -> assertThat(refused.model()).isEqualTo(DECISION_MODEL))
                .hasMessageContaining(String.valueOf(CLAIMED_WINDOW));
        assertThat(routed(AgentId.READINESS, DECISION_MODEL, "skipped-disabled") - refusedBefore).isEqualTo(1);
        assertThat(modelCalls(DECISION_MODEL)).as("no call reached Ollama").isZero();
    }

    @Test
    void designPassesOverItsDisabledFallbackWhenClaudeCannotBeReached() {
        double unreachableBefore = routed(AgentId.DESIGN_COMPONENTS, CLAUDE, "failed-provider-unreachable");
        double passedOverBefore = routed(AgentId.DESIGN_COMPONENTS, DESIGN_FALLBACK, "skipped-disabled");

        assertThatThrownBy(() -> this.catalog
                .require(AgentId.DESIGN_COMPONENTS, ComponentBrief.class, ComponentDraft.class)
                .run(new ComponentBrief(STORY), Sessions.fresh()))
                .isInstanceOfSatisfying(StepFailureException.class,
                        exhausted -> assertThat(exhausted.failure().reason()).isEqualTo("no-model-available"));
        assertThat(routed(AgentId.DESIGN_COMPONENTS, CLAUDE, "failed-provider-unreachable") - unreachableBefore)
                .isEqualTo(1);
        assertThat(routed(AgentId.DESIGN_COMPONENTS, DESIGN_FALLBACK, "skipped-disabled") - passedOverBefore)
                .isEqualTo(1);
        assertThat(modelCalls(DESIGN_FALLBACK)).as("no call reached Ollama").isZero();
    }

    @Test
    void healthIsOutOfServiceWhileTheJudgeIsDisabled() {
        ModelLimitsHealth health = ModelLimitsHealth.onLocalPort(this.port);

        assertThat(health.code()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        assertThat(health.status()).isEqualTo("OUT_OF_SERVICE");
        assertThat(health.models()).containsEntry(DECISION_MODEL, "disabled")
                .containsEntry(DESIGN_FALLBACK, "disabled")
                .containsEntry(CLAUDE, "unverified");
    }

    private double routed(AgentId step, String model, String outcome) {
        Counter counter = this.meters.find(AppMeters.MODEL_ROUTE)
                .tags("step", step.value(), "model", model, "outcome", outcome)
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
