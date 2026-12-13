package com.davidparry.factory.e2e;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import com.davidparry.factory.admin.SessionController;
import com.davidparry.factory.admin.SessionController.SessionView;
import com.davidparry.factory.admin.SessionController.StartRequest;
import com.davidparry.factory.testsupport.LocalOllama;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * One live requirements pass for {@code CL:chuck-smoke}. The client prefix checks
 * petstore-factory out under the session folder, and the catalog writes the person's business
 * requirements into {@code requirements/requirements.json} there, then the technical design step
 * adds technical requirements to that document and writes {@code design/technical-design.md}. It is
 * skipped when Ollama or the MCP jars are absent, so the stack suite can still run without them.
 */
@SpringBootTest
@ActiveProfiles({ "local", "ollama-judge", "git-mcp", "client-mcp" })
@Timeout(value = 15, unit = TimeUnit.MINUTES)
class ChuckSmokeE2EIT {

    private static final String CLIENT = "CL:chuck-smoke";

    private static final String OWNER = "chuck";

    private static final String REQUIREMENT = "Create a web API that accepts a name, retrieves a random joke from "
            + "https://api.chucknorris.io/jokes/random, replaces every occurrence of \"Chuck Norris\" in the joke "
            + "with the provided name regardless of capitalization, and returns the personalized joke as JSON. "
            + "Validate that the name is not empty and return a clear error message if the input is invalid or the "
            + "external API request fails.";

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private static Path sandbox;

    @Autowired
    private SessionController sessions;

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
    }

    @Test
    void aChuckSmokeRequirementIsCheckedOutAndSavedAsUserRequirements() throws Exception {
        SessionView session = this.sessions.start(new StartRequest(CLIENT, null, REQUIREMENT, List.of(), OWNER, "low",
                "https://github.com/davidparry/petstore-factory"));
        if ("awaiting-answers".equals(session.reason())) {
            session = this.sessions.interact(session.serverSessionId(), new SessionController.InteractionRequest(
                    "Yes. This request is for this application. Write its requirements."));
        }

        assertThat(session.clientId()).isEqualTo(CLIENT);
        assertThat(session.owner()).isEqualTo(OWNER);
        Path checkout = Path.of(this.sandboxRoot, session.serverSessionId(), "petstore-factory");
        assertThat(checkout).as("session %s status %s reason %s%n%s", session.serverSessionId(), session.status(),
                session.reason(), session.interactions()).isDirectory();
        assertThat(checkout.resolve(".git")).as("the petstore project is checked out").isDirectory();

        Path catalog = checkout.resolve("requirements").resolve("requirements.json");
        assertThat(catalog).as("status %s reason %s%n%s", session.status(), session.reason(), session.interactions())
                .isRegularFile();
        JsonNode document = JSON.readTree(Files.readString(catalog));
        assertThat(document.path("project").asString()).isEqualTo("petstore-factory");

        List<JsonNode> asks = new ArrayList<>();
        List<JsonNode> requirements = new ArrayList<>();
        document.path("requirements").forEach(item -> {
            if ("ask_requirement".equals(item.path("type").asString())) {
                asks.add(item);
            }
            if ("actionable_requirement".equals(item.path("type").asString())) {
                requirements.add(item);
            }
        });
        assertThat(asks).singleElement().satisfies(ask -> assertThat(ask.path("request").asString())
                .contains("Chuck Norris").contains("not empty").doesNotContain("source-fingerprint"));
        assertThat(requirements).as("one business requirement per behavior").hasSizeGreaterThanOrEqualTo(3);

        StringBuilder behavior = new StringBuilder();
        for (JsonNode requirement : requirements) {
            assertThat(requirement.path("story").asString().toLowerCase(Locale.ROOT)).contains("as a")
                    .contains("so that");
            assertThat(requirement.path("acceptance").path("by").asString()).isEqualTo("user");
            StringBuilder scenario = new StringBuilder();
            requirement.path("acceptanceCriteria").forEach(criterion -> scenario.append(criterion.asString())
                    .append('\n'));
            String lines = scenario.toString().toLowerCase(Locale.ROOT);
            assertThat(lines).contains("given").contains("when").contains("then");
            behavior.append(lines);
        }
        String text = behavior.toString();
        assertThat(text).contains("name").contains("joke").contains("chuck");

        assertThat(session.status()).as("status %s reason %s%n%s", session.status(), session.reason(),
                session.interactions()).isEqualTo("completed");
        List<JsonNode> technical = new ArrayList<>();
        document.path("requirements").forEach(item -> {
            if ("technical_requirement".equals(item.path("type").asString())) {
                technical.add(item);
            }
        });
        assertThat(technical).as("the technical design adds requirements to the catalog").isNotEmpty();
        Path design = checkout.resolve("design").resolve("technical-design.md");
        assertThat(design).as("the technical design document").isRegularFile();
        String written = Files.readString(design);
        assertThat(written).contains("# Technical design");
        for (JsonNode requirement : technical) {
            String criteria = requirement.path("acceptanceCriteria").toString().toLowerCase(Locale.ROOT);
            assertThat(criteria).contains("given").contains("when").contains("then");
            assertThat(written).contains(requirement.path("id").asString());
        }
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
