package com.davidparry.factory.e2e;

import java.util.List;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.condition.EnabledIf;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import com.davidparry.factory.domain.agent.StepAttempt;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.RunRequest;
import com.davidparry.factory.domain.run.RunResult;
import com.davidparry.factory.domain.run.RunStatus;
import com.davidparry.factory.domain.run.Runs;
import com.davidparry.factory.testsupport.PassReplies;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

/**
 * The model providers end to end: Anthropic, OpenAI and Ollama served by WireMock in their own wire
 * formats, so every call goes through Embabel's services and the provider SDKs instead of a
 * scripted model. It runs on the aws stack's profiles and only in that leg, because the providers
 * do not change with the stack.
 *
 * <p>Each provider serves steps of a whole pass, and a 5xx and a 429 hand a step to the next model
 * in its agent's chain on the step's retry. The shipped configuration runs nothing on OpenAI, so
 * design.risks moves to it here, as an environment would with {@code factory.models.agents}. A
 * failure cools its model down for a minute, so the failures run last.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles(resolver = E2EStack.Profiles.class)
@Import(E2EStack.Beans.class)
@EnabledIf(value = "onTheAwsStack", disabledReason = "the providers do not change with the stack, so only the aws leg runs them")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@DirtiesContext
@Timeout(value = 3, unit = TimeUnit.MINUTES)
class ModelProvidersE2EIT {

    private static final String DESIGN_MODEL = "claude-sonnet-5-5";

    private static final String DESIGN_FALLBACK = "qwen3.6:35b-a3b-coding-mtp-q4_K_M";

    private static final String DECISION_MODEL = "qwen3:8b-q4_K_M";

    private static final String OPENAI_MODEL = "gpt-6.1-sol";

    /** The opening line of each agent's prompt template, which picks its reply. */
    private static final String READINESS_PROMPT = "You are the readiness judge for a software factory.";

    private static final String COMPONENTS_PROMPT = "You extract the components implied by a requirements document.";

    private static final String RISKS_PROMPT = "List the risks implied by the requirements.";

    private static final String TASKS_PROMPT = "List the tasks the requirements call for.";

    private static final String TRACE_PROMPT = "List every id the components cite, each once";

    private static final String TECHNICAL_PROMPT = "The message gives the requirements, the component draft";

    private static final String STORY = """
            REQ-1: Charge a card payment

            Acceptance criteria
            AC-1: Given a valid card, when the agent charges it, the charge is recorded in EUR.
            """;

    private static final String VERDICT = "{\"status\":\"READY\",\"confidence\":0.91,\"missing\":[],"
            + "\"criteriaChecklist\":[\"AC-1\"],\"rationale\":\"cited\"}";

    private static final ModelProviderStub PROVIDERS = new ModelProviderStub();

    @Autowired
    private Runs runs;

    static boolean onTheAwsStack() {
        return E2EStack.current() == E2EStack.AWS;
    }

    @DynamicPropertySource
    static void providersOnWireMock(DynamicPropertyRegistry registry) {
        E2EStack.AWS.start();
        E2EStack.AWS.register(registry);
        PROVIDERS.start();
        registry.add("spring.ai.anthropic.base-url", PROVIDERS::baseUrl);
        registry.add("spring.ai.anthropic.api-key", () -> ModelProviderStub.ANTHROPIC_KEY);
        registry.add("spring.ai.openai.base-url", () -> PROVIDERS.baseUrl() + "/v1");
        registry.add("spring.ai.openai.api-key", () -> ModelProviderStub.OPENAI_KEY);
        registry.add("spring.ai.ollama.base-url", PROVIDERS::baseUrl);
        registry.add("factory.models.agents.[design.risks].provider", () -> "openai");
        registry.add("factory.models.agents.[design.risks].model", () -> OPENAI_MODEL);
        registry.add("factory.models.agents.[design.risks].max-tokens", () -> 4096);
    }

    @BeforeAll
    void providersAnswerEachStep() {
        PROVIDERS.ollamaReplies(DECISION_MODEL, READINESS_PROMPT, VERDICT);
        PROVIDERS.ollamaReplies(DECISION_MODEL, TRACE_PROMPT, PassReplies.REPORT);
        PROVIDERS.ollamaReplies(DESIGN_FALLBACK, TASKS_PROMPT, PassReplies.PLAN);
        PROVIDERS.anthropicReplies(DESIGN_MODEL, COMPONENTS_PROMPT, PassReplies.DRAFT);
        PROVIDERS.anthropicReplies(DESIGN_MODEL, RISKS_PROMPT, PassReplies.RISKS);
        PROVIDERS.anthropicReplies(DESIGN_MODEL, TASKS_PROMPT, PassReplies.PLAN);
        PROVIDERS.anthropicReplies(DESIGN_MODEL, TECHNICAL_PROMPT, PassReplies.technical());
        PROVIDERS.openAiReplies(OPENAI_MODEL, RISKS_PROMPT, PassReplies.RISKS);
    }

    @AfterAll
    static void stopProviders() {
        PROVIDERS.stop();
    }

    @Test
    @Order(1)
    void eachProviderServesAStepThroughItsOwnClient() {
        String marker = "ALL-PROVIDERS";
        WorkId work = PassReplies.work();

        RunResult result = this.runs.start(RunRequest.of(work).at(PassReplies.application()), STORY + marker);

        assertThat(result.status()).as("%s; unmatched requests: %s", result.state(), PROVIDERS.unmatched())
                .isEqualTo(RunStatus.COMPLETED);
        assertThat(attempts(work)).extracting(StepAttempt::agent, StepAttempt::model, StepAttempt::succeeded)
                .containsExactly(tuple("readiness", DECISION_MODEL, true),
                        tuple("design.components", DESIGN_MODEL, true), tuple("design.risks", OPENAI_MODEL, true),
                        tuple("design.task-plan", DESIGN_MODEL, true), tuple("traceability", DECISION_MODEL, true),
                        tuple("design.technical", DESIGN_MODEL, true));
        assertThat(PROVIDERS.requests("POST", "/api/chat", marker, READINESS_PROMPT)).isEqualTo(1);
        assertThat(PROVIDERS.requests("POST", "/api/chat", marker, TRACE_PROMPT)).isEqualTo(1);
        assertThat(PROVIDERS.requests("POST", "/v1/messages", marker, COMPONENTS_PROMPT)).isEqualTo(1);
        assertThat(PROVIDERS.requests("POST", "/v1/messages", marker, TASKS_PROMPT)).isEqualTo(1);
        assertThat(PROVIDERS.requests("POST", "/v1/messages", marker, TECHNICAL_PROMPT)).isEqualTo(1);
        assertThat(PROVIDERS.requests("POST", "/v1/chat/completions", marker, RISKS_PROMPT)).isEqualTo(1);
        assertThat(PROVIDERS.unmatched()).as("a call no stub answers gets a 404 and fails its step")
                .isEqualTo("none");
    }

    @Test
    @Order(2)
    void aProviderAnswering5xxHandsTheStepToTheNextModel() {
        String outage = "OUTAGE-503";
        PROVIDERS.openAiFails(outage, 503);
        WorkId work = PassReplies.work();

        RunResult result = this.runs.start(RunRequest.of(work).at(PassReplies.application()), STORY + outage);

        assertThat(result.status()).as("%s", result.state()).isEqualTo(RunStatus.COMPLETED);
        assertThat(attempts(work)).filteredOn(attempt -> attempt.agent().equals("design.risks"))
                .extracting(StepAttempt::model, StepAttempt::succeeded)
                .as("the design category's model is next in the chain")
                .containsExactly(tuple(OPENAI_MODEL, false), tuple(DESIGN_MODEL, true));
        assertThat(PROVIDERS.requests("POST", "/v1/chat/completions", outage))
                .as("OpenAI's SDK asked again before the step failed").isGreaterThan(1);
        assertThat(PROVIDERS.requests("POST", "/v1/messages", outage, RISKS_PROMPT)).isEqualTo(1);
    }

    @Test
    @Order(3)
    void aRateLimitedModelHandsTheStepToItsFallback() {
        String surge = "SURGE-429";
        PROVIDERS.anthropicRateLimits(surge, TASKS_PROMPT, 1);
        WorkId work = PassReplies.work();

        RunResult result = this.runs.start(RunRequest.of(work).at(PassReplies.application()), STORY + surge);

        assertThat(result.status()).as("%s", result.state()).isEqualTo(RunStatus.COMPLETED);
        assertThat(attempts(work)).filteredOn(attempt -> attempt.agent().equals("design.task-plan"))
                .extracting(StepAttempt::model, StepAttempt::succeeded)
                .as("the Ollama fallback answered")
                .containsExactly(tuple(DESIGN_MODEL, false), tuple(DESIGN_FALLBACK, true));
        assertThat(PROVIDERS.requests("POST", "/v1/messages", surge, TASKS_PROMPT))
                .as("Anthropic's SDK waited out retry-after and asked again").isGreaterThan(1);
        assertThat(PROVIDERS.requests("POST", "/api/chat", surge, TASKS_PROMPT)).isEqualTo(1);
    }

    private List<StepAttempt> attempts(WorkId work) {
        return this.runs.board(work).orElseThrow().stream()
                .filter(StepAttempt.class::isInstance)
                .map(StepAttempt.class::cast)
                .toList();
    }
}
