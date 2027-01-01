package com.davidparry.factory.live;

import java.util.List;
import java.util.concurrent.TimeUnit;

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
import com.davidparry.factory.domain.readiness.ReadinessVerdict;
import com.davidparry.factory.domain.readiness.RequirementsDocument;
import com.davidparry.factory.testsupport.LocalOllama;
import com.davidparry.factory.testsupport.ModelLimitsHealth;
import com.davidparry.factory.testsupport.Sessions;
import com.davidparry.factory.testsupport.Unreachable;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * A model whose pulled build is not the one its profile pins is disabled, on the digest Ollama
 * itself reports: the judge's profile pins a build no registry serves, so its call is refused
 * before a prompt is sent and {@code /actuator/health} is out of service, while design's fallback,
 * pulled at the build its profile pins, stays verified. Anthropic is pointed at a port nothing
 * listens on, so no key leaves the machine. No model is called.
 *
 * <p>Opt-in with {@code mvn verify -Pollama}, with both models pulled; pick others with
 * {@code -Dlive.decision.model} and {@code -Dlive.design.model}.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("local")
@Timeout(value = 2, unit = TimeUnit.MINUTES)
class PinnedBuildOllamaIT {

    private static final String DECISION_MODEL = System.getProperty("live.decision.model", "qwen3.6:35b-a3b-nvfp4");

    private static final String DESIGN_FALLBACK = System.getProperty("live.design.model",
            "qwen3.6:35b-a3b-coding-mtp-q4_K_M");

    private static final String CLAUDE = "claude-sonnet-5-5";

    /** A build no registry serves. */
    private static final String NEVER_BUILT = "sha256:" + "0".repeat(64);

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
    static void theJudgePinnedToABuildNoOneServes(DynamicPropertyRegistry registry) {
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
        registry.add("factory.models.profiles.[" + DECISION_MODEL + "].digest", () -> NEVER_BUILT);
    }

    @Test
    void theJudgeIsDisabledOnTheBuildOllamaReportsAndTheFallbackIsVerified() {
        List<ModelLimitsVerifier.RoleLimits> checked = this.limits.checkAll();

        assertThat(checked).filteredOn(limits -> limits.model().equals(DECISION_MODEL)).isNotEmpty()
                .allSatisfy(limits -> {
                    assertThat(limits.status()).isEqualTo(ModelLimitsVerifier.Status.DISABLED);
                    assertThat(limits.detail()).matches("is build sha256:[0-9a-f]{12} at ollama, but its profile pins"
                            + " sha256:000000000000; pull the pinned build, or pin this one once the live suite"
                            + " passes on it");
                });
        assertThat(checked).filteredOn(limits -> limits.model().equals(DESIGN_FALLBACK)).isNotEmpty()
                .allSatisfy(limits -> assertThat(limits.status()).as(limits.detail())
                        .isEqualTo(ModelLimitsVerifier.Status.VERIFIED));
    }

    @Test
    void theJudgeIsRefusedBeforeAPromptIsSent() {
        assertThatThrownBy(() -> this.catalog
                .require(AgentId.READINESS, RequirementsDocument.class, ReadinessVerdict.class)
                .run(new RequirementsDocument(STORY), Sessions.fresh()))
                .isInstanceOfSatisfying(ModelLimitsException.class,
                        refused -> assertThat(refused.model()).isEqualTo(DECISION_MODEL))
                .hasMessageContaining("its profile pins sha256:000000000000");
        assertThat(modelCalls(DECISION_MODEL)).as("no call reached Ollama").isZero();
    }

    @Test
    void healthIsOutOfServiceWhileTheJudgeIsOnAnotherBuild() {
        ModelLimitsHealth health = ModelLimitsHealth.onLocalPort(this.port);

        assertThat(health.code()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        assertThat(health.status()).isEqualTo("OUT_OF_SERVICE");
        assertThat(health.models()).containsEntry(DECISION_MODEL, "disabled")
                .containsEntry(DESIGN_FALLBACK, "verified")
                .containsEntry(CLAUDE, "unverified");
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
