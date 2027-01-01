package com.davidparry.factory.live;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import io.micrometer.core.instrument.DistributionSummary;
import io.micrometer.core.instrument.MeterRegistry;
import org.assertj.core.api.SoftAssertions;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import com.davidparry.factory.adapter.agent.ContextSettings;
import com.davidparry.factory.adapter.llm.ModelLimitsVerifier;
import com.davidparry.factory.adapter.llm.ModelProfiles;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AttemptContext;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.StepAttempt;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.design.ComponentDraft;
import com.davidparry.factory.domain.memory.MemoryCodec;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.model.ModelProfile;
import com.davidparry.factory.domain.model.PromptUsage;
import com.davidparry.factory.domain.readiness.ArchitectureBrief;
import com.davidparry.factory.domain.readiness.CatalogDraft;
import com.davidparry.factory.domain.readiness.ReadinessVerdict;
import com.davidparry.factory.domain.run.RecordedAttempt;
import com.davidparry.factory.domain.run.RunBoard;
import com.davidparry.factory.domain.run.RunDriver;
import com.davidparry.factory.domain.run.RunRequest;
import com.davidparry.factory.domain.run.RunResult;
import com.davidparry.factory.domain.run.RunStatus;
import com.davidparry.factory.observability.AppMeters;
import com.davidparry.factory.testsupport.LocalOllama;
import com.davidparry.factory.testsupport.Unreachable;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * One scenario, three ways to pick a model, end to end on the local Ollama runtime. The same three
 * requests, a short story, a long story and then the short story again, each run through readiness
 * and then {@code design.components}, once per routing strategy: ordered tries the best model
 * first, cheapest the lowest reserved cost, best-fit the smallest window that holds the request. The
 * models that answered are compared in {@code target/routing-scenario.md}. This checks that the
 * real judge and designer produce usable answers. {@code RoutingScenarioTest} checks exact routes
 * and accounting with scripted replies through the real router.
 *
 * <p>Each request's board starts with the architecture survey and the catalog recorded as done, the
 * survey with no picture of a repository and the catalog with no criteria. The survey runs on
 * design's models, so running it would spend the one reply a budget holds before
 * {@code design.components} is measured, and its picture would reach the judge ahead of the story.
 * The catalog works through a checkout's spec server, which a run without a checkout lacks, and the
 * criteria it posts join the requirements design reads, so the windows the strategies compare would
 * move with its reply.
 *
 * <p>Design has three local models: the coder, its own and the best; the 4B, its first fallback; and
 * nvfp4, its last fallback and the judge. Their windows differ: the long story does not fit the 4B's
 * and fits the coder's. Their prices are simulated and output only, so a call's reserved cost is its
 * reply reserve times the price whatever its prompt, and the coder's and the 4B's daily dollar
 * budgets hold one reserved reply each. Whether a draft takes another call, uses up its budget or
 * needs a fallback depends on the replies Ollama actually returns. nvfp4 has no budget.
 *
 * <p>Opt-in with {@code mvn verify -Pollama}, with the three models pulled. Anthropic is pointed at a
 * port nothing listens on. Neither the stories nor the drafts reach the log or the report.
 */
class RoutingScenarioOllamaIT {

    private static final Logger log = LoggerFactory.getLogger(RoutingScenarioOllamaIT.class);

    private static final LocalOllama OLLAMA = LocalOllama.fromEnvironment();

    private static final String UNREACHABLE = Unreachable.baseUrl();

    private static final Producer FETCHER = Producer.source("requirements-fetcher");

    private static final String DESIGN = AgentId.DESIGN_COMPONENTS.value();

    /** A short, complete refund story; successful partial refunds are specified as well as refusals. */
    private static final String SHORT_STORY = """
            REQ-1: Refund a card payment
            Status: approved
            Feature file: features/card-refunds.feature

            As a support agent I want to refund a settled card payment, in full or in part, so that
            the customer gets their money back.

            Acceptance criteria
            AC-1: Given a settled card payment, a refund greater than zero and at most the remaining
            refundable balance returns that amount to the original card in the payment's currency.
            It reduces the refundable balance by that amount. The status becomes REFUNDED when the
            remaining balance is zero, and PARTIALLY_REFUNDED otherwise.
            AC-2: A refund larger than the remaining refundable balance is rejected with
            REFUND_EXCEEDS_BALANCE. No funds are returned and the payment is unchanged.
            AC-3: Every successful refund writes an audit record with the agent id, amount and time.
            AC-4: A refund of zero or less is rejected with INVALID_REFUND_AMOUNT, with no change.

            Out of scope: refunds of bank transfers.

            Repository: https://github.com/davidparry/petstore-factory
            """;

    /** The same feature specified in full: about 3,300 estimated tokens, more than the 4B has room for. */
    private static final String LONG_STORY = resource("routing-scenario/long-story.md");

    private static final Model CODER = new Model("coder", "qwen3.6:35b-a3b-coding-mtp-q4_K_M", 24576, 2048, 15, true);

    private static final Model SMALL = new Model("4B", "qwen3:4b-instruct-2507-q4_K_M", 12288, 1024, 1, true);

    private static final Model NVFP4 = new Model("nvfp4", "qwen3.6:35b-a3b-nvfp4", 32768, 2048, 5, false);

    /** Design's models in the configured order: its own, then its fallbacks. */
    private static final List<Model> CHAIN = List.of(CODER, SMALL, NVFP4);

    private static final List<String> STRATEGIES = List.of("ordered", "cheapest", "best-fit");

    private static final Path REPORT = Path.of("target", "routing-scenario.md");

    private static final List<Row> ROWS = new CopyOnWriteArrayList<>();

    /** What every design call reserves besides its reply, read from the running application. */
    private static final AtomicInteger TOOL_RESERVE = new AtomicInteger();

    @BeforeAll
    static void theThreeModelsArePulled() {
        OLLAMA.requirePulled(CODER.name(), SMALL.name(), NVFP4.name());
    }

    @AfterAll
    static void theStrategiesAreCompared() throws IOException {
        if (ROWS.isEmpty()) {
            return;
        }
        String report = report();
        log.info("The routing scenario, also written to {}:\n{}", REPORT.toAbsolutePath(), report);
        Files.createDirectories(REPORT.getParent());
        Files.writeString(REPORT, report);
    }

    @Nested
    class Ordered extends Scenario {

        @DynamicPropertySource
        static void ordered(DynamicPropertyRegistry registry) {
            registry.add("factory.models.design.strategy", () -> "ordered");
            registry.add("factory.models.review.strategy", () -> "ordered");
        }

        Ordered() {
            super("ordered", "best model first, in the configured order");
        }
    }

    @Nested
    class Cheapest extends Scenario {

        @DynamicPropertySource
        static void cheapest(DynamicPropertyRegistry registry) {
            registry.add("factory.models.design.strategy", () -> "cheapest");
            registry.add("factory.models.review.strategy", () -> "cheapest");
        }

        Cheapest() {
            super("cheapest", "lowest reserved cost first");
        }
    }

    @Nested
    class BestFit extends Scenario {

        @DynamicPropertySource
        static void bestFit(DynamicPropertyRegistry registry) {
            registry.add("factory.models.design.strategy", () -> "best-fit");
            registry.add("factory.models.review.strategy", () -> "best-fit");
        }

        BestFit() {
            super("best-fit", "smallest window that holds the request first");
        }
    }

    /**
     * The three requests on one strategy, in one application with its own budget ledger. Each run
     * stops at its step limit after {@code design.components}: the scenario spends one reserved reply
     * per design model, and the later design steps, which the scripted and end-to-end suites cover,
     * would spend the reply the next request is measuring.
     */
    @SpringBootTest
    @ActiveProfiles("local")
    @Import(com.davidparry.factory.testsupport.NoCheckout.class)
    abstract static class Scenario {

        @Autowired
        private RunDriver driver;

        @Autowired
        private MemoryStore memory;

        @Autowired
        private MemoryCodec codec;

        @Autowired
        private MeterRegistry meters;

        @Autowired
        private ModelLimitsVerifier limits;

        @Autowired
        private ModelProfiles profiles;

        @Autowired
        private ContextSettings settings;

        private final String strategy;

        private final String picks;

        Scenario(String strategy, String picks) {
            this.strategy = strategy;
            this.picks = picks;
        }

        @DynamicPropertySource
        static void threeDesignModelsWithSimulatedPrices(DynamicPropertyRegistry registry) {
            registry.add("spring.ai.ollama.base-url", OLLAMA::baseUrl);
            registry.add("spring.ai.anthropic.base-url", () -> UNREACHABLE);
            registry.add("factory.models.allowed",
                    () -> CHAIN.stream().map(Model::name).collect(Collectors.joining(",")));
            registry.add("factory.models.decision.model", NVFP4::name);
            // Only readiness needs extra thinking time for the long story. Other decision agents,
            // such as tests.setup, need to keep room in their windows for tool results.
            registry.add("factory.models.agents.[readiness].max-tokens", () -> 8192);
            registry.add("factory.models.design.provider", () -> "ollama");
            registry.add("factory.models.design.model", CODER::name);
            // Effort is Claude's.
            registry.add("factory.models.design.effort", () -> "");
            registry.add("factory.models.design.max-tokens", CODER::maxTokens);
            registry.add("factory.models.review.provider", () -> "ollama");
            registry.add("factory.models.review.model", CODER::name);
            registry.add("factory.models.review.effort", () -> "");
            registry.add("factory.models.review.max-tokens", CODER::maxTokens);
            // The survey and the catalog the board starts with, readiness and design.components.
            registry.add("factory.runs.max-steps", () -> 4);
            List<Model> fallbacks = CHAIN.subList(1, CHAIN.size());
            for (int i = 0; i < fallbacks.size(); i++) {
                Model fallback = fallbacks.get(i);
                String key = "factory.models.design.fallbacks[" + i + "].";
                registry.add(key + "provider", () -> "ollama");
                registry.add(key + "model", fallback::name);
                registry.add(key + "max-tokens", fallback::maxTokens);
                String reviewKey = "factory.models.review.fallbacks[" + i + "].";
                registry.add(reviewKey + "provider", () -> "ollama");
                registry.add(reviewKey + "model", fallback::name);
                registry.add(reviewKey + "max-tokens", fallback::maxTokens);
            }
            for (Model model : CHAIN) {
                String profile = "factory.models.profiles.[" + model.name() + "].";
                registry.add(profile + "num-ctx", model::numCtx);
                registry.add(profile + "input-usd-per-mtok", () -> 0);
                registry.add(profile + "output-usd-per-mtok", model::outputUsdPerMtok);
                if (model.budgeted()) {
                    registry.add("factory.models.cost-budgets.[" + model.name() + "].per-day",
                            () -> model.reservedReplyUsd().toPlainString());
                }
            }
        }

        @Test
        @Timeout(value = 20, unit = TimeUnit.MINUTES)
        void eachRequestIsReadyAndProducesAComponentDraft() {
            theModelsAreTheirPinnedBuildsWithTheScenariosWindowsAndPrices();
            SoftAssertions softly = new SoftAssertions();
            for (Request request : Request.values()) {
                Outcome outcome = run(request);
                ROWS.add(new Row(this.strategy, this.picks, request, outcome));
                log.info("{}, {}: run {}, judge {}, design {}, failed {}", this.strategy, request.label(),
                        outcome.status().code(), outcome.verdict(), outcome.design(), outcome.failed());
                assertSemanticOutcome(softly, request.label(), outcome);
            }
            softly.assertAll();
        }

        private void theModelsAreTheirPinnedBuildsWithTheScenariosWindowsAndPrices() {
            assertThat(this.limits.checkAll()).as("the limits check")
                    .filteredOn(checked -> model(checked.model()).isPresent())
                    .allSatisfy(checked -> assertThat(checked.status()).as("%s: %s", checked.model(), checked.detail())
                            .isEqualTo(ModelLimitsVerifier.Status.VERIFIED))
                    .extracting(ModelLimitsVerifier.RoleLimits::model)
                    .containsOnlyElementsOf(CHAIN.stream().map(Model::name).toList());
            for (Model model : CHAIN) {
                ModelProfile profile = this.profiles.require(model.name());
                assertThat(profile.usable()).as("the %s's usable window", model.label()).isEqualTo(model.usable());
                assertThat(profile.costMicros(PromptUsage.uncached(1_000_000), 1))
                        .as("the %s's prices: input free, output simulated", model.label())
                        .isEqualTo(model.outputUsdPerMtok());
            }
            TOOL_RESERVE.set(this.settings.reservedToolCalls() * this.settings.toolResultMaxTokens()
                    + this.settings.safetyMarginTokens());
        }

        private Outcome run(Request request) {
            WorkId work = new WorkId("routing-%s-%s-%s".formatted(this.strategy, request.key(), UUID.randomUUID()));
            this.memory.append(work, this.memory.head(work), FETCHER,
                    List.of(new NewEntry(MemoryId.REQUIREMENTS, "String", request.story())));
            done(work, AgentId.ARCHITECTURE_SURVEY, ArchitectureBrief.class, new ArchitectureBrief(""));
            done(work, AgentId.REQUIREMENTS_CATALOG, CatalogDraft.class, new CatalogDraft(List.of()));
            Map<String, Double> plannedBefore = plannedDesignTokens();
            RunResult result = this.driver.run(RunRequest.of(work));
            Map<String, Double> plannedAfter = plannedDesignTokens();

            RunBoard board = new RunBoard(this.memory, this.codec, work);
            List<RecordedAttempt> attempts = board.attempts();
            String verdict = lastSuccess(attempts, AgentId.READINESS)
                    .map(recorded -> String.valueOf(board.output(recorded, ReadinessVerdict.class).status()))
                    .orElse("none");
            int components = lastSuccess(attempts, AgentId.DESIGN_COMPONENTS)
                    .map(recorded -> board.output(recorded, ComponentDraft.class).names().size())
                    .orElse(0);
            List<StepAttempt> design = attemptsAt(attempts, AgentId.DESIGN_COMPONENTS);
            String answeredBy = design.isEmpty() ? null : design.getLast().model();
            long planned = answeredBy == null ? 0 : Math.round(
                    plannedAfter.getOrDefault(answeredBy, 0.0) - plannedBefore.getOrDefault(answeredBy, 0.0));
            return new Outcome(result.status(), result.reason(), verdict, attemptsAt(attempts, AgentId.READINESS),
                    design, attempts.stream().map(RecordedAttempt::attempt).toList(), components, planned);
        }

        /** {@code agent}'s step on {@code work}'s board, succeeded with {@code output} and no model call. */
        private <O> void done(WorkId work, AgentId agent, Class<O> type, O output) {
            StepAttempt done = StepAttempt.succeeded(AttemptContext.first(StepKey.of(agent, 1)), agent,
                    this.codec.typeOf(type), this.codec.encode(output));
            this.memory.append(work, this.memory.head(work), Producer.agent(agent.value()),
                    List.of(this.codec.entry(MemoryId.ATTEMPTS, done)));
        }

        private static void assertSemanticOutcome(SoftAssertions softly, String request, Outcome outcome) {
            softly.assertThat(outcome.status())
                    .as("%s: the run, which stopped for %s, its failed steps %s", request, outcome.reason(),
                            outcome.failed())
                    .isEqualTo(RunStatus.TERMINATED);
            softly.assertThat(outcome.reason()).as("%s: why the run stopped", request)
                    .isEqualTo(ReasonCode.STEP_LIMIT.code());
            softly.assertThat(outcome.verdict()).as("%s: the judge's verdict", request).isEqualTo("READY");
            softly.assertThat(outcome.components()).as("%s: the components drafted", request).isPositive();
            StepAttempt answered = outcome.lastDesignAttempt();
            softly.assertThat(answered).as("%s: design attempted", request).isNotNull();
            if (answered != null) {
                softly.assertThat(answered.succeeded()).as("%s: design succeeded", request).isTrue();
                softly.assertThat(model(answered.model())).as("%s: design used a configured model", request).isPresent();
                softly.assertThat(answered.routing()).as("%s: design recorded its serving model", request)
                        .contains(answered.model() + ":served");
            }
        }

        /** The prompt tokens estimated so far for design's calls, by model. */
        private Map<String, Double> plannedDesignTokens() {
            return this.meters.find(AppMeters.CONTEXT_TOKENS).tag("step", DESIGN).summaries().stream()
                    .collect(Collectors.toMap(summary -> summary.getId().getTag("model"),
                            DistributionSummary::totalAmount, Double::sum));
        }

        private static List<StepAttempt> attemptsAt(List<RecordedAttempt> attempts, AgentId agent) {
            return attempts.stream().map(RecordedAttempt::attempt)
                    .filter(attempt -> attempt.agent().equals(agent.value()))
                    .toList();
        }

        private static Optional<RecordedAttempt> lastSuccess(List<RecordedAttempt> attempts, AgentId agent) {
            return attempts.stream()
                    .filter(recorded -> recorded.attempt().agent().equals(agent.value()))
                    .filter(recorded -> recorded.attempt().succeeded())
                    .reduce((earlier, later) -> later);
        }
    }

    private enum Request {

        SHORT("short story"), LONG("long story"), SHORT_AGAIN("short story again");

        private final String label;

        Request(String label) {
            this.label = label;
        }

        String label() {
            return this.label;
        }

        String key() {
            return name().toLowerCase(Locale.ROOT).replace('_', '-');
        }

        String story() {
            return this == LONG ? LONG_STORY : SHORT_STORY;
        }
    }

    /** A design model and what the scenario sets for it: its window, reply reserve, price and budget. */
    private record Model(String label, String name, int numCtx, int maxTokens, int outputUsdPerMtok,
            boolean budgeted) {

        int usable() {
            return (int) Math.floor(this.numCtx * ModelProfile.DEFAULT_FILL_RATIO);
        }

        /** A whole reserved reply at the simulated price, which is also a budgeted model's daily budget. */
        BigDecimal reservedReplyUsd() {
            return BigDecimal.valueOf((long) this.maxTokens * this.outputUsdPerMtok).movePointLeft(6);
        }

    }

    /**
     * {@code calls} is every attempt on the board, including failures at steps other than readiness
     * or design. The survey and the catalog the board starts with called no model.
     */
    private record Outcome(RunStatus status, String reason, String verdict, List<StepAttempt> readiness,
            List<StepAttempt> design, List<StepAttempt> calls, int components, long plannedPromptTokens) {

        /** The last design attempt, whether or not it succeeded. */
        StepAttempt lastDesignAttempt() {
            return this.design.isEmpty() ? null : this.design.getLast();
        }

        /** Where a run that judged and designed stops: at its step limit, before {@code design.risks}. */
        boolean stoppedAfterDesign() {
            return this.status == RunStatus.TERMINATED && ReasonCode.STEP_LIMIT.code().equals(this.reason);
        }

        long judgeTokens() {
            return this.readiness.stream().mapToLong(StepAttempt::tokens).sum();
        }

        /** The failed attempts and their diagnostics, including when a successful reply needed a retry. */
        List<String> failed() {
            return this.calls.stream().filter(attempt -> !attempt.succeeded())
                    .map(attempt -> attempt.step() + " " + attempt.failureKind() + ":" + attempt.reason()
                            + ": " + attempt.detail())
                    .toList();
        }
    }

    private record Row(String strategy, String picks, Request request, Outcome outcome) {

        String answeredBy() {
            StepAttempt answered = this.outcome.lastDesignAttempt();
            return answered == null || !answered.succeeded() ? "none" : label(answered.model());
        }
    }

    private static String report() {
        List<Row> rows = ROWS.stream()
                .sorted(Comparator.comparingInt((Row row) -> STRATEGIES.indexOf(row.strategy()))
                        .thenComparing(Row::request))
                .toList();
        StringBuilder out = new StringBuilder("# Routing scenario on Ollama\n\n");
        out.append("Each request ran on a new work id, its architecture survey and catalog recorded as done: ")
                .append("readiness on nvfp4, then design.components on the model its strategy picked, after which ")
                .append("the run's step limit stopped it. Prices are simulated, output only. ")
                .append("Routes and usage below are observations of live replies, not expected counts.\n\n");
        out.append("## Design's models, in the configured order\n\n");
        for (Model model : CHAIN) {
            out.append(String.format(Locale.ROOT,
                    "- **%s** `%s`: a %,d-token usable window; reserves %,d tokens for the reply and %,d for tool "
                            + "results and margin; $%d per million output tokens, so a reserved reply costs $%s; %s%n",
                    model.label(), model.name(), model.usable(), model.maxTokens(), TOOL_RESERVE.get(),
                    model.outputUsdPerMtok(), model.reservedReplyUsd().toPlainString(),
                    model.budgeted() ? "a daily budget of one reply" : "no budget"));
        }
        out.append("\n## Who answered\n\n| Strategy | ")
                .append(Stream.of(Request.values()).map(Request::label).collect(Collectors.joining(" | ")))
                .append(" |\n|---|---|---|---|\n");
        for (String strategy : STRATEGIES) {
            List<Row> picked = rows.stream().filter(row -> row.strategy().equals(strategy)).toList();
            if (!picked.isEmpty()) {
                out.append("| ").append(strategy).append(" | ")
                        .append(picked.stream().map(Row::answeredBy).collect(Collectors.joining(" | ")))
                        .append(" |\n");
            }
        }
        for (String strategy : STRATEGIES) {
            List<Row> picked = rows.stream().filter(row -> row.strategy().equals(strategy)).toList();
            if (picked.isEmpty()) {
                continue;
            }
            out.append("\n## ").append(strategy).append(": ").append(picked.getFirst().picks()).append("\n\n")
                    .append("| Request | Answered by | What each model did | Prompt tokens (estimated) ")
                    .append("| Completion tokens | Simulated cost | Judge |\n|---|---|---|---|---|---|---|\n");
            for (Row row : picked) {
                StepAttempt answered = row.outcome().lastDesignAttempt();
                out.append(String.format(Locale.ROOT, "| %s | %s | %s | %s | %s | %s | %s, %,d tokens |%n",
                        row.request().label(),
                        row.outcome().stoppedAfterDesign() ? row.answeredBy()
                                : row.answeredBy() + ", run " + row.outcome().status().code() + ": "
                                        + row.outcome().reason() + (row.outcome().failed().isEmpty() ? ""
                                                : ", after " + String.join(", ", row.outcome().failed())),
                        answered == null ? "" : answered.routing().stream().map(RoutingScenarioOllamaIT::labelled)
                                .collect(Collectors.joining(", ")),
                        answered == null ? "" : String.format(Locale.ROOT, "%,d (%,d)", answered.promptTokens(),
                                row.outcome().plannedPromptTokens()),
                        answered == null ? "" : String.format(Locale.ROOT, "%,d", answered.completionTokens()),
                        answered == null ? "" : String.format(Locale.ROOT, "$%.6f", answered.costUsd()),
                        row.outcome().verdict(), row.outcome().judgeTokens()));
            }
            long tokens = picked.stream().flatMap(row -> row.outcome().design().stream())
                    .mapToLong(StepAttempt::tokens).sum();
            double cost = picked.stream().flatMap(row -> row.outcome().design().stream())
                    .mapToDouble(StepAttempt::costUsd).sum();
            out.append(String.format(Locale.ROOT, "%nDesign spent %,d tokens and $%.6f over the three requests.%n",
                    tokens, cost));
        }
        return out.toString();
    }

    private static Optional<Model> model(String name) {
        return CHAIN.stream().filter(model -> model.name().equals(name)).findFirst();
    }

    private static String label(String name) {
        return model(name).map(Model::label).orElse(name);
    }

    /** {@code qwen3:4b-instruct-2507-q4_K_M:budget} as {@code 4B:budget}. */
    private static String labelled(String routed) {
        int colon = routed.lastIndexOf(':');
        return label(routed.substring(0, colon)) + routed.substring(colon);
    }

    private static String resource(String path) {
        try (InputStream in = RoutingScenarioOllamaIT.class.getClassLoader().getResourceAsStream(path)) {
            if (in == null) {
                throw new IllegalStateException("No " + path + " on the test classpath");
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }
}
