package com.davidparry.factory.e2e;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.condition.EnabledIf;
import org.springframework.ai.chat.observation.ChatModelObservationDocumentation;
import org.springframework.ai.chat.observation.DefaultChatModelObservationConvention;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import com.davidparry.factory.adapter.llm.ModelLimitsVerifier;
import com.davidparry.factory.adapter.llm.ModelProfiles;
import com.davidparry.factory.domain.agent.AgentCatalog;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentSession;
import com.davidparry.factory.domain.agent.AttemptContext;
import com.davidparry.factory.domain.agent.StepAttempt;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.design.ComponentDraft;
import com.davidparry.factory.domain.design.RequirementsAndDraft;
import com.davidparry.factory.domain.design.RiskList;
import com.davidparry.factory.domain.design.TaskPlan;
import com.davidparry.factory.domain.memory.MemoryCodec;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.model.ModelProfile;
import com.davidparry.factory.domain.readiness.ReadinessStatus;
import com.davidparry.factory.domain.readiness.ReadinessVerdict;
import com.davidparry.factory.domain.readiness.RequirementsDocument;
import com.davidparry.factory.observability.AppMeters;
import com.davidparry.factory.testsupport.HttpProbe;
import com.davidparry.factory.testsupport.Sessions;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The model providers end to end: Anthropic, OpenAI and Ollama served by WireMock in their own wire
 * formats, so every call goes through the application's Spring AI clients and provider SDKs instead
 * of a scripted model. It runs on the aws stack's profiles and only in that leg, because the
 * providers do not change with the stack.
 *
 * <p>The limits check verifies each model against what its provider reports, each provider serves a
 * step, and a 5xx and a 429 hand the call to the next model in the agent's chain. The shipped
 * configuration runs nothing on OpenAI, so design.risks moves to it here, as an environment would
 * with {@code factory.models.agents}. A failure cools its model down for the rest of the context,
 * so the failures run last.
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

    /** The opening line of each agent's system prompt, which picks its reply. */
    private static final String READINESS_PROMPT = "You are the readiness judge for a software factory.";

    private static final String RISKS_PROMPT = "List the risks implied by the requirements.";

    private static final String TASKS_PROMPT = "List the tasks the requirements call for.";

    private static final String STORY = """
            REQ-1: Charge a card payment

            Acceptance criteria
            AC-1: Given a valid card, when the agent charges it, the charge is recorded in EUR.
            """;

    private static final String REPOSITORY = "\n\nRepository: https://github.com/davidparry/petstore-factory";

    private static final String VERDICT = "{\"status\":\"READY\",\"confidence\":0.91,\"missing\":[],"
            + "\"criteriaChecklist\":[\"AC-1\"],\"rationale\":\"cited\"}";

    private static final String RISKS = "{\"risks\":[\"AC-1 scope\"]}";

    private static final String TASKS = "{\"tasks\":[{\"id\":\"t1\",\"requirementId\":\"AC-1\",\"summary\":\"charge\"}]}";

    private static final ComponentDraft DRAFT = ComponentDraft.named("charge", "Charge");

    private static final ModelProviderStub PROVIDERS = new ModelProviderStub();

    @LocalServerPort
    private int port;

    @Autowired
    private AgentCatalog catalog;

    @Autowired
    private ModelLimitsVerifier limits;

    @Autowired
    private ModelProfiles profiles;

    @Autowired
    private MeterRegistry meters;

    @Autowired
    private MemoryStore memory;

    @Autowired
    private MemoryCodec codec;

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

    /** Each provider reports what the profile claims, so the check can only fail on how it reads them. */
    @BeforeAll
    void providersDescribeTheProfiledModels() {
        ModelProfile claude = this.profiles.require(DESIGN_MODEL);
        PROVIDERS.anthropicModel(DESIGN_MODEL, claude.contextWindow(), claude.maxOutputTokens());
        Map<String, String> digests = new LinkedHashMap<>();
        for (String model : List.of(DECISION_MODEL, DESIGN_FALLBACK)) {
            ModelProfile profile = this.profiles.require(model);
            digests.put(model, profile.digest());
            PROVIDERS.ollamaShows(model, profile.contextWindow(), List.of("completion", "tools", "thinking"));
        }
        PROVIDERS.ollamaPulled(digests);

        PROVIDERS.ollamaReplies(DECISION_MODEL, READINESS_PROMPT, VERDICT);
        PROVIDERS.ollamaReplies(DESIGN_FALLBACK, TASKS_PROMPT, TASKS);
        PROVIDERS.anthropicReplies(DESIGN_MODEL, TASKS_PROMPT, TASKS);
        PROVIDERS.anthropicReplies(DESIGN_MODEL, RISKS_PROMPT, RISKS);
        PROVIDERS.anthropicAnswers(DESIGN_MODEL, RISKS);
        PROVIDERS.openAiReplies(OPENAI_MODEL, RISKS_PROMPT, RISKS);
    }

    @AfterAll
    static void stopProviders() {
        PROVIDERS.stop();
    }

    @Test
    @Order(1)
    void everyModelIsVerifiedAgainstWhatItsProviderReports() {
        List<ModelLimitsVerifier.RoleLimits> checked = this.limits.checkAll();

        assertThat(checked).extracting(ModelLimitsVerifier.RoleLimits::model)
                .contains(DESIGN_MODEL, DESIGN_FALLBACK, DECISION_MODEL, OPENAI_MODEL);
        assertThat(checked).allSatisfy(limits -> assertThat(limits.status())
                .as("%s: %s; unmatched requests: %s", limits.model(), limits.detail(), PROVIDERS.unmatched())
                .isEqualTo(limits.model().equals(OPENAI_MODEL) ? ModelLimitsVerifier.Status.PROFILE_ONLY
                        : ModelLimitsVerifier.Status.VERIFIED));
        assertThat(PROVIDERS.requests("GET", "/v1/models/" + DESIGN_MODEL, null)).isPositive();
        assertThat(PROVIDERS.requests("POST", "/api/show", DECISION_MODEL)).isPositive();
        assertThat(PROVIDERS.requests("POST", "/api/show", DESIGN_FALLBACK)).isPositive();
        assertThat(PROVIDERS.requests("GET", "/api/tags", null)).isPositive();
        assertThat(HttpProbe.onLocalPort(this.port).health()).contains("\"status\":\"UP\"");
    }

    @Test
    @Order(2)
    void eachProviderServesAStepThroughItsOwnClient() {
        long ollamaCalls = modelCalls(DECISION_MODEL);
        long anthropicCalls = modelCalls(DESIGN_MODEL);
        long openAiCalls = modelCalls(OPENAI_MODEL);

        ReadinessVerdict verdict = this.catalog
                .require(AgentId.READINESS, RequirementsDocument.class, ReadinessVerdict.class)
                .run(new RequirementsDocument(STORY + REPOSITORY), sourced());
        TaskPlan plan = this.catalog.require(AgentId.DESIGN_TASK_PLAN, RequirementsAndDraft.class, TaskPlan.class)
                .run(new RequirementsAndDraft(STORY, DRAFT), drafted());
        RiskList risks = this.catalog.require(AgentId.DESIGN_RISKS, RequirementsDocument.class, RiskList.class)
                .run(new RequirementsDocument(STORY), Sessions.fresh());

        assertThat(verdict.status()).isEqualTo(ReadinessStatus.READY);
        assertThat(plan.tasks()).extracting(TaskPlan.Task::requirementId).containsExactly("AC-1");
        assertThat(risks.risks()).containsExactly("AC-1 scope");
        assertThat(modelCalls(DECISION_MODEL) - ollamaCalls).as("Spring AI timed the Ollama call").isEqualTo(1);
        assertThat(modelCalls(DESIGN_MODEL) - anthropicCalls).as("Spring AI timed the Anthropic call").isEqualTo(1);
        assertThat(modelCalls(OPENAI_MODEL) - openAiCalls).as("Spring AI timed the OpenAI call").isEqualTo(1);
        assertThat(PROVIDERS.requests("POST", "/api/chat", READINESS_PROMPT)).isEqualTo(1);
        assertThat(PROVIDERS.requests("POST", "/v1/messages", TASKS_PROMPT)).isEqualTo(1);
        assertThat(PROVIDERS.requests("POST", "/v1/chat/completions", RISKS_PROMPT)).isEqualTo(1);
        assertThat(PROVIDERS.unmatched()).as("a call no stub answers gets a 404 and moves to a fallback")
                .isEqualTo("none");
    }

    @Test
    @Order(3)
    void aProviderAnswering5xxHandsTheCallToTheNextModel() {
        String outage = "OUTAGE-503";
        PROVIDERS.openAiFails(outage, 503);
        double failedBefore = routed(AgentId.DESIGN_RISKS, OPENAI_MODEL, "failed-provider-unavailable");
        double servedBefore = routed(AgentId.DESIGN_RISKS, DESIGN_MODEL, "served");

        RiskList risks = this.catalog.require(AgentId.DESIGN_RISKS, RequirementsDocument.class, RiskList.class)
                .run(new RequirementsDocument(STORY + outage), Sessions.fresh());

        assertThat(risks.risks()).containsExactly("AC-1 scope");
        assertThat(PROVIDERS.requests("POST", "/v1/chat/completions", outage))
                .as("OpenAI's SDK asked once more, as spring.ai.openai.max-retries says").isEqualTo(2);
        assertThat(routed(AgentId.DESIGN_RISKS, OPENAI_MODEL, "failed-provider-unavailable") - failedBefore)
                .isEqualTo(1);
        assertThat(routed(AgentId.DESIGN_RISKS, DESIGN_MODEL, "served") - servedBefore)
                .as("the design category's model is next in the chain").isEqualTo(1);
    }

    @Test
    @Order(4)
    void aRateLimitedModelHandsTheCallToItsFallback() {
        String surge = "SURGE-429";
        PROVIDERS.anthropicRateLimits(surge, 1);
        double failedBefore = routed(AgentId.DESIGN_TASK_PLAN, DESIGN_MODEL, "failed-rate-limited");
        double servedBefore = routed(AgentId.DESIGN_TASK_PLAN, DESIGN_FALLBACK, "served");

        TaskPlan plan = this.catalog.require(AgentId.DESIGN_TASK_PLAN, RequirementsAndDraft.class, TaskPlan.class)
                .run(new RequirementsAndDraft(STORY + surge, DRAFT), drafted());

        assertThat(plan.tasks()).extracting(TaskPlan.Task::requirementId).containsExactly("AC-1");
        assertThat(PROVIDERS.requests("POST", "/v1/messages", surge))
                .as("Anthropic's SDK waited out retry-after and asked once more").isEqualTo(2);
        assertThat(routed(AgentId.DESIGN_TASK_PLAN, DESIGN_MODEL, "failed-rate-limited") - failedBefore).isEqualTo(1);
        assertThat(routed(AgentId.DESIGN_TASK_PLAN, DESIGN_FALLBACK, "served") - servedBefore)
                .as("the Ollama fallback answered").isEqualTo(1);
        assertThat(PROVIDERS.requests("POST", "/api/chat", surge)).isEqualTo(1);
    }

    /** A fresh session whose board holds the story as intake leaves it, so the readiness guard reads its repository. */
    private AgentSession sourced() {
        AgentSession session = Sessions.fresh();
        this.memory.append(session.workId(), this.memory.head(session.workId()), Producer.source("run-intake"),
                List.of(this.codec.entry(MemoryId.REQUIREMENTS, STORY + REPOSITORY)));
        return session;
    }

    /** A fresh session whose board holds {@link #DRAFT} as design leaves it, which the task plan's guard reads. */
    private AgentSession drafted() {
        AgentSession session = Sessions.fresh();
        StepAttempt draft = StepAttempt.succeeded(AttemptContext.first(StepKey.of(AgentId.DESIGN_COMPONENTS, 1)),
                AgentId.DESIGN_COMPONENTS, this.codec.typeOf(ComponentDraft.class), this.codec.encode(DRAFT));
        this.memory.append(session.workId(), this.memory.head(session.workId()),
                Producer.agent(AgentId.DESIGN_COMPONENTS.value()), List.of(this.codec.entry(MemoryId.ATTEMPTS, draft)));
        return session;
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
