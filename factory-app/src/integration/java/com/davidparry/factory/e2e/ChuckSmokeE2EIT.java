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

import io.modelcontextprotocol.client.McpSyncClient;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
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
import com.davidparry.factory.adapter.readiness.SpecCalls;
import com.davidparry.factory.admin.AdminTokenFilter;
import com.davidparry.factory.admin.HumanRequestController;
import com.davidparry.factory.admin.HumanRequestController.RequestView;
import com.davidparry.factory.admin.SessionController;
import com.davidparry.factory.admin.SessionController.SessionView;
import com.davidparry.factory.admin.SessionController.StartRequest;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentObserver;
import com.davidparry.factory.domain.readiness.SpecDocument;
import com.davidparry.factory.domain.run.RunState;
import com.davidparry.factory.testsupport.LocalOllama;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * One live requirements pass for {@code CL:chuck-smoke}, which its owner confirms before design. The
 * client prefix checks petstore-factory out under the session folder. The catalog step's
 * requirements go into its spec catalog through the checkout's spec server, accepted by
 * {@code automatic}, and the run waits for a person. Chuck confirms them with his own admin token:
 * the decision names {@code person:chuck}, and the catalog records each business requirement accepted
 * by {@code user} and the ask confirmed and ready. The technical design step then adds requirements
 * to {@code requirements/technical.json}, accepted by {@code automatic}, and writes
 * {@code design/technical-design.md}, and {@code validate_spec} passes on the catalog, asked of a spec
 * server the test starts from the jar the factory carries. It answers up to three clarifications,
 * because a live judge may ask again. It checks shapes and words, not coverage: a behavior of the
 * request that no requirement holds does not fail it. It is skipped when Ollama or the git and
 * client MCP jars are absent, so the stack suite can still run without them. Each run gets an
 * application and a sandbox of its own: the factory remembers the catalog it wrote for
 * petstore-factory, so a run again in the same application would find that catalog drifted.
 */
@SpringBootTest
@ActiveProfiles({ "local", "ollama-judge", "git-mcp", "client-mcp" })
@Timeout(value = 20, unit = TimeUnit.MINUTES)
class ChuckSmokeE2EIT {

    private static final String CLIENT = "CL:chuck-smoke";

    private static final String OWNER = "chuck";

    private static final String TOKEN = "chuck-smoke-token";

    private static final String REQUIREMENT = "Create a web API that accepts a name, retrieves a random joke from "
            + "https://api.chucknorris.io/jokes/random, replaces every occurrence of \"Chuck Norris\" in the joke "
            + "with the provided name regardless of capitalization, and returns the personalized joke as JSON. "
            + "Validate that the name is not empty and return a clear error message if the input is invalid or the "
            + "external API request fails.";

    private static final String ANSWER = "Yes. This request is for this application. Write its requirements.";

    private static final int ROUNDS = 3;

    private static final List<String> ENDED = List.of("completed", "failed", "escalated", "terminated");

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private static Path sandbox;

    @Autowired
    private SessionController sessions;

    @Autowired
    private HumanRequestController requests;

    @Autowired
    private Environment environment;

    @Value("${factory.sandbox.root}")
    private String sandboxRoot;

    @BeforeAll
    static void theJudgeIsPulled() {
        Assumptions.assumeTrue(judgeIsReady(),
                "Ollama with qwen3:8b-q4_K_M and the git and client MCP jars are required");
    }

    private static boolean judgeIsReady() {
        try {
            LocalOllama.fromEnvironment().requirePulled("qwen3:8b-q4_K_M");
            return Files.isRegularFile(jar(repo(), "factory-git-mcp"))
                    && Files.isRegularFile(jar(repo(), "factory-client-mcp"));
        }
        catch (RuntimeException ex) {
            return false;
        }
    }

    @DynamicPropertySource
    static void checkOutIntoAFreshSandbox(DynamicPropertyRegistry registry) throws Exception {
        sandbox = Files.createTempDirectory("chuck-smoke");
        Path repo = repo();
        String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        registry.add("factory.sandbox.root", sandbox::toString);
        registry.add("GIT_MCP_COMMAND", () -> java);
        registry.add("GIT_MCP_JAR", () -> jar(repo, "factory-git-mcp").toString());
        registry.add("CLIENT_MCP_COMMAND", () -> java);
        registry.add("CLIENT_MCP_JAR", () -> jar(repo, "factory-client-mcp").toString());
        registry.add("factory.governance.owner", () -> OWNER);
        registry.add("factory.admin.people." + OWNER, () -> TOKEN);
    }

    @Test
    @DirtiesContext
    void aChuckSmokeRequirementIsConfirmedByItsOwnerBeforeItsDesign() throws Exception {
        SessionView session = this.sessions.start(new StartRequest(CLIENT, null, REQUIREMENT, List.of(), OWNER, "low",
                "https://github.com/davidparry/petstore-factory"));
        String work = session.serverSessionId();
        for (int round = 1; RunState.AWAITING_ANSWERS.equals(session.reason()); round++) {
            assertThat(round).as("the judge still asks after %d answers%n%s", ROUNDS, session.interactions())
                    .isLessThanOrEqualTo(ROUNDS);
            session = this.sessions.interact(work, new SessionController.InteractionRequest(ANSWER));
        }

        assertThat(session.clientId()).isEqualTo(CLIENT);
        assertThat(session.owner()).isEqualTo(OWNER);
        Path checkout = Path.of(this.sandboxRoot, work, "petstore-factory");
        assertThat(checkout).as("session %s status %s reason %s%n%s", work, session.status(), session.reason(),
                session.interactions()).isDirectory();
        assertThat(checkout.resolve(".git")).as("the petstore project is checked out").isDirectory();
        Path catalog = checkout.resolve("requirements").resolve("requirements.json");
        assertThat(catalog).as("status %s reason %s%n%s", session.status(), session.reason(), session.interactions())
                .isRegularFile();

        assertThat(session.reason()).as("design waits for a person: status %s%n%s", session.status(),
                session.interactions()).isEqualTo("awaiting-approval");
        RequestView confirm = open(work).orElseThrow();
        assertThat(confirm.rule()).isEqualTo("confirm");
        JsonNode ask = ask(catalog);
        assertThat(ask.path("decomposition").path("confirmed").asBoolean()).as("no person confirmed it yet").isFalse();
        assertThat(derived(catalog, ask, false)).as("one business requirement per behavior")
                .hasSizeGreaterThanOrEqualTo(3)
                .allSatisfy(requirement -> assertThat(by(requirement)).as("written through the spec server")
                        .isEqualTo("automatic"));

        MockMvc admin = MockMvcBuilders.standaloneSetup(this.requests)
                .addFilters(new AdminTokenFilter(this.environment)).build();
        admin.perform(post("/api/admin/works/{work}/human-requests/{id}/answer", work, confirm.id())
                .header("Authorization", "Bearer " + TOKEN).header("Idempotency-Key", "chuck-confirms")
                .contentType(MediaType.APPLICATION_JSON).content("{\"outcome\":\"approve\"}"))
                .andExpect(status().isAccepted());
        session = settled(work, confirm.id());

        assertThat(session.status()).as("status %s reason %s%n%s", session.status(), session.reason(),
                session.interactions()).isEqualTo("completed");
        assertThat(this.requests.requests(work)).filteredOn(request -> request.id().equals(confirm.id()))
                .singleElement().extracting(RequestView::decidedBy).isEqualTo("person:" + OWNER);
        ask = ask(catalog);
        assertThat(ask.path("decomposition").path("confirmed").asBoolean()).as("the person confirmed it").isTrue();
        assertThat(ask.path("decomposition").path("ready").asBoolean()).as("its proposals are settled").isTrue();
        StringBuilder behavior = new StringBuilder();
        for (JsonNode requirement : derived(catalog, ask, false)) {
            assertThat(by(requirement)).as("%s, which the person confirmed", requirement.path("id").asString())
                    .isEqualTo("user");
            assertThat(requirement.path("story").asString().toLowerCase(Locale.ROOT)).contains("as a")
                    .contains("so that");
            String lines = scenario(requirement);
            assertThat(lines).contains("given").contains("when").contains("then");
            behavior.append(lines);
        }
        assertThat(behavior.toString()).contains("name").contains("joke").contains("chuck");

        List<JsonNode> technical = derived(catalog, ask, true);
        assertThat(technical).as("the technical design adds requirements to requirements/technical.json").isNotEmpty();
        Path design = checkout.resolve("design").resolve("technical-design.md");
        assertThat(design).as("the technical design document").isRegularFile();
        String written = Files.readString(design);
        assertThat(written).startsWith("# Technical design");
        for (JsonNode requirement : technical) {
            String id = requirement.path("id").asString();
            assertThat(by(requirement)).as("%s, which no person confirms", id).isEqualTo("automatic");
            assertThat(scenario(requirement)).contains("given").contains("when").contains("then");
            assertThat(written).contains("## " + id);
        }

        try (SpecSessions own = SpecSessions.start(new SpecJar(SpecJar.BUNDLED), Duration.ofMinutes(1))) {
            McpSyncClient spec = own.client(checkout)
                    .orElseThrow(() -> new AssertionError(own.require(checkout).orElse("no spec server")));
            assertThat(SpecCalls.validate(spec, AgentId.DESIGN_TECHNICAL, AgentObserver.none()))
                    .as("validate_spec on the catalog, from a spec server of this test's own").isEmpty();
        }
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
                .contains("Chuck Norris").contains("not empty").doesNotContain("source-fingerprint"));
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
