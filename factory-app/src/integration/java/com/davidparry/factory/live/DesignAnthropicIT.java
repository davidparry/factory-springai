package com.davidparry.factory.live;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.anthropic.models.messages.Usage;
import com.embabel.agent.api.common.ExecutingOperationContext;
import com.embabel.common.textio.template.TemplateRenderer;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import io.micrometer.observation.Observation;
import io.micrometer.observation.ObservationHandler;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.observation.ChatModelObservationContext;
import org.springframework.ai.chat.observation.ChatModelObservationDocumentation;
import org.springframework.ai.chat.observation.DefaultChatModelObservationConvention;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import com.davidparry.factory.adapter.llm.ModelPrices;
import com.davidparry.factory.adapter.llm.SpendStore;
import com.davidparry.factory.adapter.pass.AgentPacks;
import com.davidparry.factory.config.ModelsProperties;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.design.ComponentDraft;
import com.davidparry.factory.testsupport.AnthropicApi;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The component draft on Anthropic's API: a smoke test that the real provider accepts the request
 * Embabel builds for this application, answers in JSON our records parse, and reads back from its
 * prompt cache what an earlier call wrote, with each call's spend at the configured prices.
 *
 * <p>Opt-in with {@code mvn verify -Panthropic} and {@code ANTHROPIC_API_KEY} set; it spends a few
 * cents. The profile sets {@code -Dlive.anthropic=true}, and without that flag the class is skipped,
 * so a run from an IDE spends nothing either. The free Models API is asked first, and every test is
 * skipped when Anthropic is down. Every other suite answers with {@code ScriptedChatModel}. The
 * judge's Ollama model is not called.
 */
@SpringBootTest
@Import(DesignAnthropicIT.Usages.class)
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

    /** What Anthropic reported for every chat call, as Spring AI's observation of the call carries it. */
    @TestConfiguration(proxyBeanMethods = false)
    static class Usages {

        @Bean
        Reported reportedUsages() {
            return new Reported();
        }
    }

    static final class Reported implements ObservationHandler<ChatModelObservationContext> {

        private final List<Usage> usages = new CopyOnWriteArrayList<>();

        @Override
        public boolean supportsContext(Observation.Context context) {
            return context instanceof ChatModelObservationContext;
        }

        @Override
        public void onStop(ChatModelObservationContext context) {
            ChatResponse response = context.getResponse();
            if (response != null && response.getMetadata().getUsage() != null
                    && response.getMetadata().getUsage().getNativeUsage() instanceof Usage usage) {
                this.usages.add(usage);
            }
        }

        List<Usage> since(int count) {
            return List.copyOf(this.usages.subList(count, this.usages.size()));
        }

        int count() {
            return this.usages.size();
        }
    }

    @Autowired
    private ObjectProvider<ExecutingOperationContext> contexts;

    @Autowired
    private AgentPacks packs;

    @Autowired
    private TemplateRenderer templates;

    @Autowired
    private SpendStore spend;

    @Autowired
    private ModelsProperties models;

    @Autowired
    private Clock clock;

    @Autowired
    private MeterRegistry meters;

    @Autowired
    private Reported reported;

    @Value("${factory.models.design.model}")
    private String designModel;

    private LiveSteps steps;

    @BeforeAll
    void anthropicIsUp() {
        String key = System.getenv("ANTHROPIC_API_KEY");
        if (key == null || key.isBlank()) {
            throw new IllegalStateException("Set ANTHROPIC_API_KEY to run -Panthropic; it calls the real API");
        }
        new AnthropicApi(AnthropicOkHttpClient.builder().apiKey(key).build()).requireUp(this.designModel);
        this.steps = new LiveSteps(this.contexts, this.packs, this.templates);
    }

    @DynamicPropertySource
    static void failOnAnthropic(DynamicPropertyRegistry registry) {
        // A failing Anthropic call must fail the test, not be answered by the Ollama fallback.
        registry.add("factory.models.design.fallbacks", () -> "");
        // The key the Models API was asked with, which SPRING_AI_ANTHROPIC_API_KEY would otherwise override.
        registry.add("spring.ai.anthropic.api-key", () -> System.getenv("ANTHROPIC_API_KEY"));
    }

    @Test
    void theDraftParsesAndTheCallIsReported() {
        long callsBefore = modelCalls();
        Instant since = this.clock.instant();

        ComponentDraft draft = this.steps.ask(AgentId.DESIGN_COMPONENTS, ComponentDraft.class, STORY, null);

        log.info("design.components on {} drafted {}", this.designModel, draft.names());
        assertThat(draft.names()).isNotEmpty();
        assertThat(modelCalls() - callsBefore).as("Spring AI timed the real call").isPositive();
        assertThat(spent(since)).as("the call is spent under the agent").isNotEmpty()
                .allSatisfy(entry -> assertThat(entry.costMicros()).isPositive());
    }

    /**
     * The same long requirement drafted twice inside the cache's five minutes: the first call writes
     * its prompt to the cache and the second reads it back. Embabel prices the prompt tokens Anthropic
     * reports, which leave out the tokens written to or read from the cache, so each call's spend is
     * its reported input and output tokens at the configured prices.
     */
    @Test
    void aRepeatedPromptIsReadFromTheCacheAndSpentAtTheConfiguredPrices() {
        Instant since = this.clock.instant();
        int before = this.reported.count();

        assertThat(this.steps.ask(AgentId.DESIGN_COMPONENTS, ComponentDraft.class, LONG_STORY, null).names())
                .isNotEmpty();
        assertThat(this.steps.ask(AgentId.DESIGN_COMPONENTS, ComponentDraft.class, LONG_STORY, null).names())
                .isNotEmpty();

        List<Usage> calls = this.reported.since(before);
        log.info("design.components twice on {}: {}", this.designModel, calls);
        assertThat(calls).hasSize(2);
        assertThat(calls.get(0).cacheCreationInputTokens()).as("the first call wrote its prompt to the cache")
                .hasValueSatisfying(tokens -> assertThat(tokens).isPositive());
        assertThat(calls.get(1).cacheReadInputTokens()).as("the second call read it back")
                .hasValueSatisfying(tokens -> assertThat(tokens).isPositive());
        ModelPrices prices = this.models.prices().get(this.designModel);
        assertThat(spent(since)).extracting(SpendStore.Entry::costMicros)
                .containsExactly(micros(calls.get(0), prices), micros(calls.get(1), prices));
        assertThat(spent(since)).extracting(SpendStore.Entry::tokens)
                .containsExactly(calls.get(0).inputTokens() + calls.get(0).outputTokens(),
                        calls.get(1).inputTokens() + calls.get(1).outputTokens());
    }

    private List<SpendStore.Entry> spent(Instant since) {
        return this.spend.since(AgentId.DESIGN_COMPONENTS.value() + "|" + this.designModel, since);
    }

    /** Dollars per million tokens are micro-dollars per token. */
    private static long micros(Usage usage, ModelPrices prices) {
        return prices.input().multiply(BigDecimal.valueOf(usage.inputTokens()))
                .add(prices.output().multiply(BigDecimal.valueOf(usage.outputTokens())))
                .longValue();
    }

    private long modelCalls() {
        return this.meters.find(DefaultChatModelObservationConvention.DEFAULT_NAME)
                .tag(ChatModelObservationDocumentation.LowCardinalityKeyNames.REQUEST_MODEL.asString(), this.designModel)
                .timers()
                .stream()
                .mapToLong(Timer::count)
                .sum();
    }
}
