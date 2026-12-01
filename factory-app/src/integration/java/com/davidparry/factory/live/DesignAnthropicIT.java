package com.davidparry.factory.live;

import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.DistributionSummary;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.anthropic.AnthropicChatModel;
import org.springframework.ai.chat.observation.ChatModelObservationDocumentation;
import org.springframework.ai.chat.observation.DefaultChatModelObservationConvention;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import com.davidparry.factory.adapter.llm.ModelLimitsVerifier;
import com.davidparry.factory.adapter.llm.ModelProfiles;
import com.davidparry.factory.adapter.llm.TokenLedger;
import com.davidparry.factory.domain.agent.AgentCatalog;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AttemptContext;
import com.davidparry.factory.domain.agent.AttemptReport;
import com.davidparry.factory.domain.agent.ModelRole;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.design.ComponentDraft;
import com.davidparry.factory.domain.model.PromptUsage;
import com.davidparry.factory.domain.readiness.RequirementsDocument;
import com.davidparry.factory.observability.AppMeters;
import com.davidparry.factory.testsupport.AnthropicApi;
import com.davidparry.factory.testsupport.Sessions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

/**
 * The component draft on Anthropic's API: a smoke test that the real provider accepts the request
 * this application builds, answers in JSON our records parse, and reads back from its prompt cache
 * what an earlier call wrote, at the prices the budgets are kept at.
 *
 * <p>Opt-in with {@code mvn verify -Panthropic} and {@code ANTHROPIC_API_KEY} set; it spends a few
 * cents. The profile sets {@code -Dlive.anthropic=true}, and without that flag the class is skipped,
 * so a run from an IDE spends nothing either. The free Models API is asked first, and every test is
 * skipped when Anthropic is down. Every other suite answers with {@code ScriptedChatModel}. The
 * judge's Ollama model is not called.
 */
@SpringBootTest
@EnabledIfSystemProperty(named = "live.anthropic", matches = "true",
        disabledReason = "it spends real tokens; run it with mvn verify -Panthropic")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@Timeout(value = 3, unit = TimeUnit.MINUTES)
class DesignAnthropicIT {

    private static final Logger log = LoggerFactory.getLogger(DesignAnthropicIT.class);

    private static final String STORY = """
            REQ-1: Refund a card payment

            Acceptance criteria
            AC-1: Given a settled card payment, when the agent refunds it, the payment status becomes REFUNDED.
            AC-2: Every refund writes an audit record with the agent id, the amount and the time.
            """;

    /** Longer than the shortest prompt Anthropic caches, whichever model design runs on. */
    private static final String LONG_STORY = STORY + IntStream.rangeClosed(3, 120)
            .mapToObj(n -> ("AC-%d: Given a settled card payment of %d.00 EUR, when the agent refunds %d.00 EUR"
                    + " of it, the payment keeps 100.00 EUR and the audit record names the agent.%n")
                    .formatted(n, 100 + n, n))
            .collect(Collectors.joining());

    @Autowired
    private ModelLimitsVerifier limits;

    @Autowired
    private TokenLedger ledger;

    @Autowired
    private ModelProfiles profiles;

    @Autowired
    private Clock clock;

    @Autowired
    private AgentCatalog catalog;

    @Autowired
    private MeterRegistry meters;

    @Autowired
    private AnthropicChatModel anthropic;

    @Value("${factory.models.design.model}")
    private String designModel;

    @BeforeAll
    void anthropicIsUp() {
        String key = System.getenv("ANTHROPIC_API_KEY");
        if (key == null || key.isBlank()) {
            throw new IllegalStateException("Set ANTHROPIC_API_KEY to run -Panthropic; it calls the real API");
        }
        new AnthropicApi(this.anthropic.getAnthropicClient()).requireUp(this.designModel);
    }

    @DynamicPropertySource
    static void checkTheDesignProfileAgainstTheProvider(DynamicPropertyRegistry registry) {
        registry.add("factory.models.verify-limits", () -> true);
        // A failing Anthropic call must fail the test, not be answered by the Ollama fallback.
        registry.add("factory.models.design.fallbacks", () -> "");
    }

    @Test
    void anthropicAgreesWithTheDesignProfile() {
        ModelLimitsVerifier.RoleLimits limits = this.limits.check(ModelRole.DESIGN);

        log.info("design on {}: {} ({})", limits.model(), limits.status(), limits.detail());
        assertThat(limits.status()).as(limits.detail()).isEqualTo(ModelLimitsVerifier.Status.VERIFIED);
    }

    @Test
    void theDraftParsesAndTheCallIsReported() {
        long callsBefore = modelCalls();
        long plansBefore = contextPlans();

        ComponentDraft draft = this.catalog
                .require(AgentId.DESIGN_COMPONENTS, RequirementsDocument.class, ComponentDraft.class)
                .run(new RequirementsDocument(STORY), Sessions.fresh());

        log.info("design.components on {} drafted {}", this.designModel, draft.names());
        assertThat(draft.names()).isNotEmpty();
        assertThat(modelCalls() - callsBefore).as("Spring AI timed the real call").isPositive();
        assertThat(contextPlans() - plansBefore).as("the prompt was planned against the window").isEqualTo(1);
    }

    /**
     * The same long requirement drafted twice inside the cache's five minutes: the first call writes
     * its prompt to the cache and the second reads it back. Both cost the same everywhere: on their
     * attempts, in the ledger the budgets are kept in, on the cost meter, and as the tokens the token
     * meter counted by type at the profile's cache prices.
     */
    @Test
    void aRepeatedPromptIsReadFromTheCacheAndCostsTheSameEverywhere() {
        Instant since = this.clock.instant();
        Map<String, Double> tokensBefore = tokensByType();
        double costBefore = meteredCost();

        AttemptReport first = draft(LONG_STORY);
        AttemptReport second = draft(LONG_STORY);

        Map<String, Long> tokens = new TreeMap<>();
        tokensByType().forEach((type, count) -> tokens.put(type,
                Math.round(count - tokensBefore.getOrDefault(type, 0.0))));
        log.info("design.components twice on {}: {} tokens, ${} then ${}", this.designModel, tokens,
                first.costUsd(), second.costUsd());
        assertThat(tokens.getOrDefault("cache_write", 0L)).as("the first call wrote its prompt to the cache")
                .isPositive();
        assertThat(tokens.getOrDefault("cache_read", 0L)).as("the second call read it back").isPositive();

        long costMicros = first.costMicros() + second.costMicros();
        TokenLedger.Spend spent = this.ledger.spentSince(this.designModel, since);
        assertThat(spent.tokens()).as("the ledger counts every prompt token, cached or not")
                .isEqualTo(first.tokens() + second.tokens());
        assertThat(spent.costMicros()).as("the ledger's cost").isEqualTo(costMicros);
        assertThat(meteredCost() - costBefore).as(AppMeters.MODEL_COST)
                .isCloseTo(costMicros / 1_000_000.0, within(1e-9));
        PromptUsage prompt = new PromptUsage(tokens.getOrDefault("input", 0L), tokens.getOrDefault("cache_read", 0L),
                tokens.getOrDefault("cache_write", 0L), 0);
        assertThat(this.profiles.require(this.designModel).costMicros(prompt, tokens.getOrDefault("output", 0L)))
                .as("the metered tokens at the cache prices, rounded once instead of per call")
                .isCloseTo(costMicros, within(2L));
    }

    private AttemptReport draft(String story) {
        AttemptContext attempt = AttemptContext.first(StepKey.of(AgentId.DESIGN_COMPONENTS, 1));
        ComponentDraft draft = this.catalog
                .require(AgentId.DESIGN_COMPONENTS, RequirementsDocument.class, ComponentDraft.class)
                .run(new RequirementsDocument(story), Sessions.fresh().withAttempt(attempt));
        assertThat(draft.names()).isNotEmpty();
        return attempt.report();
    }

    /** What {@code app.ai.model.tokens} has counted for design on its model, by type. */
    private Map<String, Double> tokensByType() {
        Map<String, Double> tokens = new TreeMap<>();
        this.meters.find(AppMeters.MODEL_TOKENS)
                .tags("step", AgentId.DESIGN_COMPONENTS.value(), "model", this.designModel)
                .counters()
                .forEach(counter -> tokens.merge(counter.getId().getTag("type"), counter.count(), Double::sum));
        return tokens;
    }

    private double meteredCost() {
        Counter counter = this.meters.find(AppMeters.MODEL_COST)
                .tags("step", AgentId.DESIGN_COMPONENTS.value(), "model", this.designModel)
                .counter();
        return counter == null ? 0 : counter.count();
    }

    private long modelCalls() {
        return this.meters.find(DefaultChatModelObservationConvention.DEFAULT_NAME)
                .tag(ChatModelObservationDocumentation.LowCardinalityKeyNames.REQUEST_MODEL.asString(), this.designModel)
                .timers()
                .stream()
                .mapToLong(Timer::count)
                .sum();
    }

    private long contextPlans() {
        return this.meters.find(AppMeters.CONTEXT_TOKENS)
                .tag("step", AgentId.DESIGN_COMPONENTS.value())
                .summaries()
                .stream()
                .mapToLong(DistributionSummary::count)
                .sum();
    }
}
