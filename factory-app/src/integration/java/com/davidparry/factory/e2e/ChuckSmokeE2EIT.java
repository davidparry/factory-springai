package com.davidparry.factory.e2e;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import io.modelcontextprotocol.client.McpSyncClient;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.env.Environment;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import com.davidparry.factory.adapter.agent.SpecJar;
import com.davidparry.factory.adapter.agent.SpecSessions;
import com.davidparry.factory.adapter.graph.WorkflowView;
import com.davidparry.factory.adapter.readiness.SpecCalls;
import com.davidparry.factory.admin.AdminTokenFilter;
import com.davidparry.factory.admin.HumanRequestController;
import com.davidparry.factory.admin.HumanRequestController.RequestView;
import com.davidparry.factory.admin.SessionController;
import com.davidparry.factory.admin.SessionController.SessionView;
import com.davidparry.factory.admin.SessionController.StartRequest;
import com.davidparry.factory.admin.WorkflowController;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentObserver;
import com.davidparry.factory.domain.agent.StepAttempt;
import com.davidparry.factory.domain.delivery.DeliveryBuild;
import com.davidparry.factory.domain.delivery.DeliveryReview;
import com.davidparry.factory.domain.delivery.DevelopmentDraft;
import com.davidparry.factory.domain.design.ComponentDraft;
import com.davidparry.factory.domain.design.DesignReview;
import com.davidparry.factory.domain.design.RiskList;
import com.davidparry.factory.domain.design.TaskPlan;
import com.davidparry.factory.domain.design.TechnicalDesign;
import com.davidparry.factory.domain.design.TraceabilityReport;
import com.davidparry.factory.domain.memory.MemoryCodec;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.route.RouteSteps;
import com.davidparry.factory.domain.readiness.ArchitectureBrief;
import com.davidparry.factory.domain.readiness.ReadinessStatus;
import com.davidparry.factory.domain.readiness.ReadinessVerdict;
import com.davidparry.factory.domain.readiness.RepositoryUrls.Found;
import com.davidparry.factory.domain.readiness.SessionRepositories;
import com.davidparry.factory.domain.readiness.SpecDocument;
import com.davidparry.factory.domain.run.RecordedAttempt;
import com.davidparry.factory.domain.run.RunBoard;
import com.davidparry.factory.domain.run.RunState;
import com.davidparry.factory.domain.testing.ArchitectureReview;
import com.davidparry.factory.domain.testing.ProjectFacts;
import com.davidparry.factory.domain.testing.RedCheck;
import com.davidparry.factory.domain.testing.RedTests;
import com.davidparry.factory.domain.testing.ScenarioDraft;
import com.davidparry.factory.domain.testing.TestRun;
import com.davidparry.factory.testsupport.LocalOllama;
import com.davidparry.factory.testsupport.Unreachable;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * One live run of a pet adoption request for {@code CL:petstore-smoke} through every step of the
 * graph, which its owner confirms before design. The client id's {@code CL} prefix looks up
 * petstore-factory, the pet store the request is about, and the run checks it out under the session
 * folder. The architecture survey reads that checkout and the readiness judge calls the request
 * ready; the test answers up to three clarifications, because a live judge may ask anyway. The
 * catalog step's requirements go into the checkout's spec catalog through its spec server, accepted
 * by {@code automatic}, and the run waits for a person. Chuck confirms them with his own admin token:
 * the decision names {@code person:chuck}, and the catalog records each business requirement
 * accepted by {@code user} and the ask confirmed and ready. The component draft, the risks, the task
 * plan and the traceability report follow, each tracing the criteria the draft cites. The design
 * review reads them against the checkout and may send the components or the task plan back for
 * another round; a last round that still asks for changes waits for a person, and Chuck approves it
 * unread. The technical design adds requirements to {@code requirements/technical.json}, accepted by
 * {@code automatic}, and writes {@code design/technical-design.md}. A technology choice it leaves
 * open waits for a person, and Chuck approves it unread. A requirement it writes that the spec
 * server holds back leaves the ask not ready, and the run asks Chuck to confirm the catalog again:
 * only his approval of that request records it accepted by {@code user}. The test branch then
 * wires Cucumber into petstore-factory, writes a feature tagged with each requirement it covers,
 * unit tests tagged the same and the stubs or methods they call, and runs them with this host's
 * build: the run is RED, its new tests failing on a stub's {@code UnsupportedOperationException}.
 * The architecture review reads them against the requirements, the design and the code they touch,
 * and may send the scenarios or the tests back for another round; a final review that still asks
 * for changes waits for a person, and Chuck approves that unread too. After development the same
 * approved tests must pass verification, the judge and final architecture review must agree, and
 * the catalog must mark the requirements implemented. The test asks its own spec server to validate
 * that catalog. It runs only with {@code -Dlive.delivery.profile=local-ollama-chuck}; once selected,
 * missing models or MCP jars fail the test. Each run
 * gets an application and a sandbox of its own: the factory remembers the catalog it wrote for
 * petstore-factory, so a run again in the same application would find that catalog drifted.
 */
@SpringBootTest
@ActiveProfiles({ "local", "ollama-judge", "git-mcp", "client-mcp" })
@EnabledIfSystemProperty(named = "live.delivery.profile", matches = "local-ollama-chuck")
@Timeout(value = 30, unit = TimeUnit.MINUTES)
class ChuckSmokeE2EIT {

    private static final String CLIENT = "CL:petstore-smoke";

    private static final String PETSTORE = "https://github.com/davidparry/petstore-factory";

    private static final String OWNER = "chuck";

    private static final String TOKEN = "chuck-smoke-token";

    private static final String JUDGE = "qwen3:8b-q4_K_M";

    private static final String CODER = "qwen3.6:35b-a3b-coding-mtp-q4_K_M";

    private static final String REQUIREMENT = "As a customer, I want to adopt a pet that is already in the catalog, so "
            + "that the store records that adoption.\n\n"
            + "Given a pet named \"Fido\" is in the catalog, when a customer adopts \"Fido\", then the adoption is "
            + "accepted.\n"
            + "Given no pet named \"Fido\" is in the catalog, when a customer adopts \"Fido\", then the adoption is "
            + "refused.";

    private static final String ANSWER = "Yes. This request is for this application. Write its requirements.";

    private static final int ROUNDS = 3;

    /** Every step of the graph, in the order a run first reaches them. */
    private static final List<String> STEPS = RouteSteps.NAMES;

    /**
     * The steps this smoke walks. The test configuration leaves assurance off, so the security
     * checkpoints and the option selection stay on the graph and are not run.
     */
    private static final List<String> WALKED = STEPS.stream()
            .filter(step -> !step.equals(AgentId.SECURITY_REVIEW.value())
                    && !step.equals(AgentId.ARCHITECTURE_SELECT.value()))
            .toList();

    private static final List<String> ENDED = List.of("completed", "failed", "escalated", "terminated");

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private static Path sandbox;

    @Autowired
    private SessionController sessions;

    @Autowired
    private HumanRequestController requests;

    @Autowired
    private WorkflowController workflows;

    @Autowired
    private SessionRepositories repositories;

    @Autowired
    private MemoryStore memory;

    @Autowired
    private MemoryCodec codec;

    @Autowired
    private Environment environment;

    @Value("${factory.sandbox.root}")
    private String sandboxRoot;

    @BeforeAll
    static void deliveryPrerequisitesArePresent() {
        LocalOllama.fromEnvironment().requirePulled(JUDGE, CODER);
        for (String module : List.of("factory-git-mcp", "factory-client-mcp")) {
            assertThat(jar(repo(), module)).isRegularFile();
        }
    }

    @DynamicPropertySource
    static void checkOutIntoAFreshSandbox(DynamicPropertyRegistry registry) throws Exception {
        sandbox = Files.createTempDirectory("petstore-smoke");
        Path repo = repo();
        String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        registry.add("factory.sandbox.root", sandbox::toString);
        registry.add("GIT_MCP_COMMAND", () -> java);
        registry.add("GIT_MCP_JAR", () -> jar(repo, "factory-git-mcp").toString());
        registry.add("CLIENT_MCP_COMMAND", () -> java);
        registry.add("CLIENT_MCP_JAR", () -> jar(repo, "factory-client-mcp").toString());
        registry.add("factory.governance.owner", () -> OWNER);
        registry.add("factory.admin.people." + OWNER, () -> TOKEN);
        registry.add("spring.ai.ollama.base-url", () -> LocalOllama.fromEnvironment().baseUrl());
        registry.add("spring.ai.anthropic.base-url", Unreachable::baseUrl);
        registry.add("spring.ai.anthropic.api-key", () -> "not-set");
        registry.add("spring.ai.openai.base-url", Unreachable::baseUrl);
        registry.add("spring.ai.openai.api-key", () -> "not-set");
        registry.add("factory.models.allowed", () -> JUDGE + "," + CODER);
        registry.add("factory.models.design.provider", () -> "ollama");
        registry.add("factory.models.design.model", () -> CODER);
        registry.add("factory.models.design.effort", () -> "");
        registry.add("factory.models.design.prompt-cache", () -> "off");
        registry.add("factory.models.design.max-tokens", () -> 4096);
        registry.add("factory.models.review.provider", () -> "ollama");
        registry.add("factory.models.review.model", () -> CODER);
        registry.add("factory.models.review.effort", () -> "");
        registry.add("factory.models.review.prompt-cache", () -> "off");
        registry.add("factory.models.review.max-tokens", () -> 4096);
        registry.add("factory.models.review.fallbacks", () -> "");
        // Full test sources and Cucumber glue need more than 8K of output and enough context
        // to retain the prompt after reserving that reply and the tool results.
        registry.add("factory.models.agents.[tests.unit].max-tokens", () -> 16384);
        registry.add("factory.models.agents.[tests.unit].num-ctx", () -> 65536);
    }

    @Test
    @DirtiesContext
    void anAdoptionRequestRunsEveryStepAndItsOwnerConfirmsTheCatalogBeforeDesign() throws Exception {
        assertThat(this.environment.getActiveProfiles())
                .containsExactlyInAnyOrder("local", "ollama-judge", "git-mcp", "client-mcp");
        SessionView session = this.sessions.start(new StartRequest(CLIENT, null, REQUIREMENT, List.of(), OWNER, "low",
                PETSTORE, null));
        String work = session.serverSessionId();
        for (int round = 1; RunState.AWAITING_ANSWERS.equals(session.reason()); round++) {
            assertThat(round).as("the judge still asks after %d answers%n%s", ROUNDS, session.interactions())
                    .isLessThanOrEqualTo(ROUNDS);
            session = this.sessions.interact(work, new SessionController.InteractionRequest(ANSWER));
        }

        assertThat(session.clientId()).isEqualTo(CLIENT);
        assertThat(session.owner()).isEqualTo(OWNER);
        assertThat(this.repositories.projects(board(work).view())).extracting(Found::url)
                .as("the repositories %s looks up", CLIENT).containsExactly(PETSTORE);
        Path checkout = Path.of(this.sandboxRoot, work, "petstore-factory");
        assertThat(checkout).as("session %s status %s reason %s%n%s", work, session.status(), session.reason(),
                session.interactions()).isDirectory();
        assertThat(checkout.resolve(".git")).as("the petstore project is checked out").isDirectory();
        Path catalog = checkout.resolve("requirements").resolve("requirements.json");
        assertThat(catalog).as("status %s reason %s%n%s", session.status(), session.reason(), session.interactions())
                .isRegularFile();

        assertThat(session.reason()).as("design waits for a person: status %s, open request %s, failed attempts %s%n%s",
                session.status(), open(work).map(request -> request.kind() + " on " + request.step() + ": "
                        + request.reason()).orElse("none"), failures(work), session.interactions())
                .isEqualTo("awaiting-approval");
        RequestView confirm = open(work).orElseThrow();
        assertThat(confirm.rule()).isEqualTo("confirm");
        JsonNode ask = ask(catalog);
        assertThat(ask.path("decomposition").path("confirmed").asBoolean()).as("no person confirmed it yet").isFalse();
        JsonNode proposals = ask.path("proposals");
        assertThat(derived(catalog, ask, false)).as("the request's business requirements").isNotEmpty()
                .allSatisfy(requirement -> assertThat(by(requirement))
                        .as("written through the spec server, whose review of the ask's proposals found %s", proposals)
                        .isEqualTo("automatic"));

        MockMvc admin = MockMvcBuilders.standaloneSetup(this.requests)
                .addFilters(new AdminTokenFilter(this.environment)).build();
        approve(admin, work, confirm, "chuck-confirms");
        session = settled(work, confirm.id());
        for (Optional<RequestView> asked = open(work); asked.isPresent(); asked = open(work)) {
            RequestView request = asked.get();
            assertThat(request).as("after the confirmation only a choice the technical design left open, a final "
                    + "design or architecture review that still asks for changes, or a requirement the technical "
                    + "design wrote that the spec server held back, waits for a person: %s", request.reason())
                    .extracting(RequestView::kind, RequestView::agent)
                    .isIn(List.of("review", AgentId.ARCHITECTURE_DESIGN_REVIEW.value()),
                            List.of("review", AgentId.DESIGN_TECHNICAL.value()),
                            List.of("review", AgentId.ARCHITECTURE_REVIEW.value()),
                            List.of("review", AgentId.REQUIREMENTS_CATALOG.value()));
            if (AgentId.REQUIREMENTS_CATALOG.value().equals(request.agent())) {
                assertThat(request.rule()).as("the catalog asks again only to confirm").isEqualTo("confirm");
            }
            approve(admin, work, request, "chuck-approves-" + request.id());
            session = settled(work, request.id());
        }

        assertThat(session.status()).as("status %s reason %s, failed attempts %s%n%s", session.status(),
                session.reason(), failures(work), session.interactions()).isEqualTo("completed");
        List<RequestView> confirmations = this.requests.requests(work).stream()
                .filter(request -> "confirm".equals(request.rule())).toList();
        assertThat(confirmations).extracting(RequestView::id).as("the first confirmation").startsWith(confirm.id());
        assertThat(confirmations).extracting(RequestView::decidedBy).as("every confirmation is the person's")
                .containsOnly("person:" + OWNER);
        everyStepIsDone(work);
        everyStepLeftItsOutput(work);
        assertThat(board(work).attempts().stream().map(RecordedAttempt::attempt)
                .filter(StepAttempt::succeeded).filter(attempt -> attempt.modelCalls() > 0)
                .map(StepAttempt::model).toList())
                .as("the model-backed steps used the real local judge and coder")
                .containsOnly(JUDGE, CODER);
        ask = ask(catalog);
        assertThat(ask.path("decomposition").path("confirmed").asBoolean()).as("the person confirmed it").isTrue();
        assertThat(ask.path("decomposition").path("ready").asBoolean()).as("its proposals are settled").isTrue();
        StringBuilder behavior = new StringBuilder();
        for (JsonNode requirement : derived(catalog, ask, false)) {
            assertThat(by(requirement)).as("%s, which the person confirmed", requirement.path("id").asString())
                    .isEqualTo("user");
            assertThat(requirement.path("status").asString()).isEqualTo("implemented");
            assertThat(requirement.path("story").asString().toLowerCase(Locale.ROOT)).contains("as a")
                    .contains("so that");
            String lines = scenario(requirement);
            assertThat(lines).contains("given").contains("when").contains("then");
            behavior.append(lines);
        }
        assertThat(behavior.toString()).as("both of the request's outcomes").contains("fido").contains("adopt")
                .contains("accept").contains("refus");

        List<JsonNode> technical = derived(catalog, ask, true);
        assertThat(technical).as("the technical design adds requirements to requirements/technical.json").isNotEmpty();
        Path design = checkout.resolve("design").resolve("technical-design.md");
        assertThat(design).as("the technical design document").isRegularFile();
        String written = Files.readString(design);
        assertThat(written).startsWith("# Technical design");
        List<String> confirmedBy = confirmations.size() > 1 ? List.of("automatic", "user") : List.of("automatic");
        for (JsonNode requirement : technical) {
            String id = requirement.path("id").asString();
            assertThat(by(requirement)).as("%s, which a person confirms only when the spec server held it back and"
                    + " the run asked again", id).isIn(confirmedBy);
            assertThat(scenario(requirement)).contains("given").contains("when").contains("then");
            assertThat(written).contains("## " + id);
            assertThat(requirement.path("status").asString()).isEqualTo("implemented");
        }
        theDesignReviewLetTheDesignStand(work, design);
        theTestsProvedRedBeforeTheCandidatePassed(work, checkout);
        theReviewLetTheTestsStand(work, design);

        try (SpecSessions own = SpecSessions.start(new SpecJar(SpecJar.BUNDLED), Duration.ofMinutes(1))) {
            McpSyncClient spec = own.client(checkout)
                    .orElseThrow(() -> new AssertionError(own.require(checkout).orElse("no spec server")));
            assertThat(SpecCalls.validate(spec, AgentId.DESIGN_TECHNICAL, AgentObserver.none()))
                    .as("validate_spec on the catalog, from a spec server of this test's own").isEmpty();
        }
    }

    /** The run walked the whole graph: it completed, and every step node holds an attempt that succeeded. */
    private void everyStepIsDone(String work) {
        assertThat(WorkflowView.shape().nodes()).filteredOn(node -> "step".equals(node.kind()))
                .extracting(WorkflowView.Node::id).as("the graph's steps").containsExactlyElementsOf(STEPS);
        WorkflowView.Workflow workflow = this.workflows.workflow(work);
        assertThat(workflow.clientId()).isEqualTo(CLIENT);
        assertThat(workflow.status()).isEqualTo("completed");
        assertThat(workflow.active()).isEqualTo("complete");
        assertThat(workflow.nodes()).filteredOn(node -> WALKED.contains(node.id())).hasSameSizeAs(WALKED)
                .allSatisfy(node -> {
                    assertThat(node.state()).as("%s after %s", node.id(), node.attempts()).isEqualTo("done");
                    assertThat(node.attempts()).extracting(WorkflowView.Attempt::result).as(node.id())
                            .contains(StepAttempt.Result.SUCCEEDED.name());
                });
    }

    /**
     * What each step left on the board: the survey's picture of the checkout, a ready verdict, a
     * component draft, risks and a task plan, and a traceability report and a technical design that
     * trace the criteria the draft cites.
     */
    private void everyStepLeftItsOutput(String work) {
        RunBoard board = board(work);
        assertThat(output(board, AgentId.ARCHITECTURE_SURVEY, ArchitectureBrief.class).narrative())
                .as("the survey's picture of the checkout").isNotBlank();
        assertThat(output(board, AgentId.READINESS, ReadinessVerdict.class).status()).isEqualTo(ReadinessStatus.READY);
        Set<String> cited = output(board, AgentId.DESIGN_COMPONENTS, ComponentDraft.class).components().stream()
                .flatMap(component -> component.requirementIds().stream()).collect(Collectors.toSet());
        assertThat(cited).as("the criteria the component draft cites").isNotEmpty();
        assertThat(output(board, AgentId.DESIGN_RISKS, RiskList.class).risks()).as("the risks").isNotEmpty();
        assertThat(output(board, AgentId.DESIGN_TASK_PLAN, TaskPlan.class).tasks()).as("the task plan").isNotEmpty()
                .allSatisfy(task -> assertThat(cited).contains(task.requirementId()));
        assertThat(output(board, AgentId.TRACEABILITY, TraceabilityReport.class).coveredRequirementIds())
                .as("the traceability report").hasSameElementsAs(cited);
        assertThat(output(board, AgentId.DESIGN_TECHNICAL, TechnicalDesign.class).changes())
                .as("the technical design's changes").isNotEmpty()
                .allSatisfy(change -> assertThat(cited).contains(change.requirementId()));
    }

    /**
     * What the design review left: its newest round approved the components and the task plan, after
     * which a review that sent the design back ends the technical design with what it found; or that
     * round was the last, still asked for changes, and Chuck let it stand.
     */
    private void theDesignReviewLetTheDesignStand(String work, Path design) throws Exception {
        RunBoard board = board(work);
        DesignReview review = output(board, AgentId.ARCHITECTURE_DESIGN_REVIEW, DesignReview.class);
        long rounds = board.attempts().stream().filter(recorded -> recorded.attempt().agent()
                .equals(AgentId.ARCHITECTURE_DESIGN_REVIEW.value())
                && recorded.attempt().result() == StepAttempt.Result.SUCCEEDED).count();
        if (review.approved()) {
            if (rounds > 1) {
                assertThat(Files.readString(design)).as("a design review that sent the design back first")
                        .contains("## Architecture review").contains("- Design round 1: ");
            }
            return;
        }
        assertThat(review.last()).as("a design review that still asks for changes on its last round: %s",
                review.findings()).isTrue();
        assertThat(Files.readString(design)).as("the findings Chuck let stand")
                .contains("let stand by a person: ");
        assertThat(this.requests.requests(work))
                .filteredOn(request -> request.agent().equals(AgentId.ARCHITECTURE_DESIGN_REVIEW.value())).last()
                .extracting(RequestView::outcome, RequestView::decidedBy).containsExactly("approve", "person:" + OWNER);
    }

    /**
     * What the architecture review left: its newest round approved the tests, after which a review
     * that sent a step back ends the technical design with what it found; or that round was the last,
     * still asked for changes, and Chuck let it stand.
     */
    private void theReviewLetTheTestsStand(String work, Path design) throws Exception {
        RunBoard board = board(work);
        ArchitectureReview review = output(board, AgentId.ARCHITECTURE_REVIEW, ArchitectureReview.class);
        long rounds = board.attempts().stream().filter(recorded -> recorded.attempt().agent()
                .equals(AgentId.ARCHITECTURE_REVIEW.value()) && recorded.attempt().result() == StepAttempt.Result.SUCCEEDED)
                .count();
        if (review.approved()) {
            if (rounds > 1) {
                assertThat(Files.readString(design)).as("a review that sent a step back first")
                        .contains("## Architecture review");
            }
            return;
        }
        assertThat(review.last()).as("a review that still asks for changes on its last round: %s", review.findings())
                .isTrue();
        assertThat(this.requests.requests(work))
                .filteredOn(request -> request.agent().equals(AgentId.ARCHITECTURE_REVIEW.value())).last()
                .extracting(RequestView::outcome, RequestView::decidedBy).containsExactly("approve", "person:" + OWNER);
    }

    /**
     * What the test branch left in petstore-factory: Cucumber wired into its unit, each scenario in a
     * feature file tagged with the requirement it covers, unit tests tagged the same and the stubs or the
     * methods they call, and a RED run whose new failures include a stub's
     * {@code UnsupportedOperationException}.
     */
    private void theTestsProvedRedBeforeTheCandidatePassed(String work, Path checkout) throws Exception {
        RunBoard board = board(work);
        ProjectFacts.Target target = ProjectFacts.newest(board.view()).testable().stream()
                .filter(found -> found.repository().equals("petstore-factory")).findFirst()
                .orElseThrow(() -> new AssertionError("petstore-factory has no unit the factory tests"));
        assertThat(target.unit().frameworks()).filteredOn(ProjectFacts.Framework::wired)
                .extracting(ProjectFacts.Framework::id).as("the frameworks its build runs").contains("cucumber-jvm");
        Path unit = checkout.resolve(target.unit().id()).normalize();
        ScenarioDraft draft = output(board, AgentId.TESTS_SCENARIOS, ScenarioDraft.class);
        assertThat(draft.scenarios()).as("the scenarios").isNotEmpty().allSatisfy(placed -> assertThat(
                Files.readString(checkout.resolve(placed.feature().path())))
                .contains("@" + placed.scenario().requirementId()).contains(placed.scenario().name()));
        RedTests tests = output(board, AgentId.TESTS_UNIT, RedTests.class);
        assertThat(tests.files()).as("the unit tests").anySatisfy(file -> assertThat(file.tagged()).isNotEmpty())
                .allSatisfy(file -> assertThat(unit.resolve(file.path())).isRegularFile());
        assertThat(tests.stubs().size() + tests.members().size()).as("the stubs and the methods").isPositive();
        TestRun red = TestRun.recorded(board.view()).stream().filter(run -> TestRun.RED.equals(run.kind()))
                .reduce((older, newer) -> newer).orElseThrow(() -> new AssertionError("no RED run was recorded"));
        assertThat(red.status()).as(red.summary()).isEqualTo(TestRun.FAILED);
        assertThat(red.newFailures(TestRun.baseline(board.view(), red.repository(), red.unit()).orElse(null)))
                .as("the tests that fail now").anySatisfy(failure -> {
                    assertThat(failure.type()).isEqualTo("java.lang.UnsupportedOperationException");
                    assertThat(failure.message()).startsWith(RedCheck.NOT_IMPLEMENTED);
                });
        var development = output(board, AgentId.DEVELOPMENT_IMPLEMENT, DevelopmentDraft.class);
        var build = output(board, AgentId.BUILD_CHECK, DeliveryBuild.class);
        assertThat(development.evidence()).isNotNull();
        assertThat(development.evidence().changes()).isNotEmpty().allSatisfy(change ->
                assertThat(Files.readString(checkout.resolve(change.path()))).isEqualTo(change.after()));
        assertThat(build.fingerprint()).isEqualTo(development.evidence().fingerprint());
        assertThat(DeliveryBuild.check(build.fingerprint(), tests.runs(), build.runs()).status())
                .isEqualTo(DeliveryBuild.Status.GREEN);
        assertThat(output(board, AgentId.DEVELOPMENT_VALIDATE, DeliveryReview.class).approved()).isTrue();
        assertThat(output(board, AgentId.ARCHITECTURE_DELIVERY_REVIEW, DeliveryReview.class).approved()).isTrue();
    }

    /** Every attempt of {@code work} that did not succeed: its step, failure kind, reason and detail. */
    private List<String> failures(String work) {
        return this.workflows.workflow(work).nodes().stream().flatMap(node -> node.attempts().stream())
                .filter(attempt -> !attempt.result().equals(StepAttempt.Result.SUCCEEDED.name()))
                .map(attempt -> attempt.step() + " " + attempt.failureKind() + " " + attempt.reason() + ": "
                        + attempt.detail())
                .toList();
    }

    private RunBoard board(String work) {
        return new RunBoard(this.memory, this.codec, new WorkId(work));
    }

    /** The output of the newest attempt at {@code agent} that succeeded. */
    private static <T> T output(RunBoard board, AgentId agent, Class<T> type) {
        RecordedAttempt newest = board.attempts().stream()
                .filter(recorded -> recorded.attempt().agent().equals(agent.value())
                        && recorded.attempt().result() == StepAttempt.Result.SUCCEEDED)
                .reduce((older, newer) -> newer)
                .orElseThrow(() -> new AssertionError(agent.value() + " has no attempt that succeeded"));
        return board.output(newest, type);
    }

    /** Chuck approves {@code request} with his own token, which starts the run again. */
    private static void approve(MockMvc admin, String work, RequestView request, String key) throws Exception {
        admin.perform(post("/api/admin/works/{work}/human-requests/{id}/answer", work, request.id())
                .header("Authorization", "Bearer " + TOKEN).header("Idempotency-Key", key)
                .contentType(MediaType.APPLICATION_JSON).content("{\"outcome\":\"approve\"}"))
                .andExpect(status().isAccepted());
    }

    /** The session once its run went on from request {@code answered}: it ended, or it waits on something new. */
    private SessionView settled(String work, String answered) throws InterruptedException {
        while (true) {
            SessionView session = this.sessions.session(work).getFirst();
            boolean asking = "waiting".equals(session.status())
                    && (RunState.AWAITING_ANSWERS.equals(session.reason())
                            || open(work).filter(request -> !request.id().equals(answered)).isPresent());
            if (ENDED.contains(session.status()) || asking) {
                return session;
            }
            Thread.sleep(2000);
        }
    }

    private Optional<RequestView> open(String work) {
        return this.requests.requests(work).stream().filter(request -> "open".equals(request.status()))
                .reduce((older, newer) -> newer);
    }

    /** The one ask the run recorded in the catalog at {@code root} or a file it includes. */
    private static JsonNode ask(Path root) throws Exception {
        List<JsonNode> asks = items(root).stream()
                .filter(item -> "ask_requirement".equals(item.path("type").asString())).toList();
        assertThat(asks).singleElement().satisfies(ask -> assertThat(ask.path("request").asString())
                .contains("adopt a pet").contains("\"Fido\"").contains("refused")
                .doesNotContain("source-fingerprint"));
        return asks.getFirst();
    }

    /**
     * The requirements derived from {@code ask}: those in {@code requirements/technical.json} when
     * {@code technical}, else those in the other files.
     */
    private static List<JsonNode> derived(Path root, JsonNode ask, boolean technical) throws Exception {
        String id = ask.path("id").asString();
        List<JsonNode> technicalFile = items(root.resolveSibling(SpecDocument.TECHNICAL));
        List<JsonNode> found = new ArrayList<>();
        for (JsonNode item : items(root)) {
            if (id.equals(item.path("parent").asString()) && technicalFile.contains(item) == technical) {
                found.add(item);
            }
        }
        return found;
    }

    /** Every requirement in the catalog at {@code root} and the files it includes. */
    private static List<JsonNode> items(Path root) throws Exception {
        return items(root, new HashSet<>());
    }

    private static List<JsonNode> items(Path file, Set<Path> seen) throws Exception {
        List<JsonNode> found = new ArrayList<>();
        if (!seen.add(file.normalize()) || !Files.isRegularFile(file)) {
            return found;
        }
        JsonNode document = JSON.readTree(Files.readString(file));
        document.path("requirements").forEach(found::add);
        for (JsonNode include : document.path("includes")) {
            found.addAll(items(file.resolveSibling(include.asString()), seen));
        }
        return found;
    }

    private static String by(JsonNode requirement) {
        return requirement.path("acceptance").path("by").asString();
    }

    /** The requirement's criteria read together, lowercase, one per line. */
    private static String scenario(JsonNode requirement) {
        StringBuilder scenario = new StringBuilder();
        requirement.path("acceptanceCriteria").forEach(criterion -> scenario.append(criterion.asString()).append('\n'));
        return scenario.toString().toLowerCase(Locale.ROOT);
    }

    private static Path repo() {
        Path cwd = Path.of("").toAbsolutePath();
        if (Files.isDirectory(cwd.resolve("factory-git-mcp"))) {
            return cwd;
        }
        Path parent = cwd.getParent();
        if (parent != null && Files.isDirectory(parent.resolve("factory-git-mcp"))) {
            return parent;
        }
        throw new IllegalStateException("Cannot find the repository root from " + cwd);
    }

    private static Path jar(Path repo, String module) {
        Path target = repo.resolve(module).resolve("target");
        try (var jars = Files.list(target)) {
            return jars.filter(path -> path.getFileName().toString().startsWith(module + "-")
                    && path.getFileName().toString().endsWith(".jar")
                    && !path.getFileName().toString().contains("sources")
                    && !path.getFileName().toString().contains("javadoc"))
                    .max(java.util.Comparator.comparing(path -> path.getFileName().toString()))
                    .orElseThrow(() -> new IllegalStateException("No " + module + " jar in " + target));
        }
        catch (java.io.IOException ex) {
            throw new IllegalStateException("No " + module + " jar in " + target, ex);
        }
    }
}
