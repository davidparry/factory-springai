package com.davidparry.factory.bench;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.DynamicNode;
import org.junit.jupiter.api.TestFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.evaluation.FactCheckingEvaluator;
import org.springframework.ai.document.Document;
import org.springframework.ai.evaluation.EvaluationRequest;
import org.springframework.ai.evaluation.EvaluationResponse;
import org.springframework.ai.ollama.OllamaChatModel;
import org.springframework.ai.ollama.api.OllamaApi;
import org.springframework.ai.ollama.api.OllamaChatOptions;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import com.davidparry.factory.adapter.improvement.ImprovementRunner;
import com.davidparry.factory.adapter.llm.ModelProvider;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.DynamicContainer.dynamicContainer;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;

/**
 * The agent bench: the registry's checks first, then every registered agent on its cases and their
 * variants, one container per agent with one test per case, and last each label's floor. A suite
 * names itself and how its models answer: the offline gate scripts them, a live suite runs every
 * agent its provider serves and reports each one it skips with the reason. The factory boots with
 * in-process memory and the synthetic MCP server as its one MCP connection, and a step's try runs
 * once: Embabel's action retry would ask the model again for a case that is about one try.
 *
 * <p>{@code -Dbench.agent} and {@code -Dbench.cases} narrow the run to agents, and to case ids or
 * labels; {@code -Dbench.repeats} runs each case again, for stability; {@code -Dbench.seed} picks
 * the variants' text; {@code -Dbench.record=true} records each live run that passes;
 * {@code -Dbench.factcheck=<ollama model>} adds that model's fact check of each live output to the
 * report.
 */
@SpringBootTest(webEnvironment = WebEnvironment.NONE,
        properties = { "factory.improvement.enabled=false", "factory.runs.retry.max-attempts=1" })
@ActiveProfiles("local")
@Import(BenchConfig.class)
public abstract class AgentBenchSuite {

    /** Where the reports go, under the module's build folder. */
    public static final Path REPORTS = Path.of("target", "agent-bench");

    @Autowired
    protected AgentBenchRegistry registry;

    @Autowired
    private PassRunner pass;

    @Autowired
    private ImprovementRunner improvement;

    @Value("${spring.ai.ollama.base-url:http://localhost:11434}")
    private String ollama;

    @DynamicPropertySource
    static void syntheticMcpServer(DynamicPropertyRegistry registry) {
        SyntheticMcpServer server = SyntheticMcpServer.shared();
        registry.add("spring.ai.mcp.client.streamable-http.connections.synthetic.url", server::url);
        registry.add("spring.ai.mcp.client.streamable-http.connections.synthetic.endpoint",
                () -> SyntheticMcpServer.ENDPOINT);
    }

    /** Which suite this is. */
    protected abstract BenchManifest.Suite suite();

    /**
     * Loads what the models answer for {@code run} before it runs, and returns the case to run: a
     * live suite has nothing to load and runs the case as it stands.
     */
    protected AgentCase prepare(BenchEntry entry, AgentCase run) {
        return run;
    }

    /** The scripted turns {@code run} left unused, or {@code null} when the suite does not script. */
    protected List<String> leftovers(BenchEntry entry, AgentCase run) {
        return null;
    }

    /** Hard checks the suite adds to every run, such as a recording that has gone stale. */
    protected List<CaseChecks.Check> extraChecks(BenchEntry entry, AgentCase run) {
        return List.of();
    }

    protected final boolean live() {
        return suite() != BenchManifest.Suite.OFFLINE;
    }

    /** Why this suite does not run {@code entry}, or empty when it does. */
    protected Optional<String> skip(BenchEntry entry) {
        if (!entry.manifest().runsOn().contains(suite())) {
            return Optional.of("its bench.yml runs-on leaves out " + suite().code());
        }
        ModelProvider served = switch (suite()) {
            case OFFLINE -> null;
            case OLLAMA -> ModelProvider.OLLAMA;
            case MODELJARS -> ModelProvider.MODELJARS;
        };
        if (served != null && entry.model().provider() != served) {
            return Optional.of("it runs on " + entry.model() + " here, which the " + suite().code()
                    + " suite does not serve");
        }
        return Optional.empty();
    }

    @TestFactory
    public Stream<DynamicNode> agentBench() {
        long seed = Long.getLong("bench.seed", CaseVariants.SEED);
        int repeats = Math.max(1, Integer.getInteger("bench.repeats", 1));
        BenchReport report = new BenchReport(REPORTS, suite(), seed);
        List<DynamicNode> nodes = new ArrayList<>();
        nodes.add(dynamicTest("registry", () -> {
            report.registry(this.registry);
            assertTrue(this.registry.problems().isEmpty(), () -> "The agent bench registry has problems:\n"
                    + String.join("\n", this.registry.problems()));
        }));
        if (!this.registry.problems().isEmpty()) {
            return nodes.stream();
        }
        for (BenchEntry entry : this.registry.entries()) {
            if (!selected(entry)) {
                continue;
            }
            Optional<String> skipped = skip(entry);
            if (skipped.isPresent()) {
                report.skipped(entry, skipped.get());
                nodes.add(dynamicTest(entry.id() + " skipped", () -> Assumptions.abort(entry.id() + ": " + skipped.get())));
                continue;
            }
            List<DynamicNode> tests = new ArrayList<>();
            for (AgentCase run : cases(entry, seed)) {
                for (int repeat = 1; repeat <= repeats; repeat++) {
                    int number = repeat;
                    tests.add(dynamicTest(run.id() + (repeats > 1 ? " #" + number : ""),
                            () -> runCase(entry, run, number, report)));
                }
            }
            tests.add(dynamicTest("floors", () -> floors(entry, report)));
            nodes.add(dynamicContainer(entry.id() + " on " + entry.model(), tests));
        }
        nodes.add(dynamicTest("skips", report::writeSkips));
        return nodes.stream();
    }

    private void runCase(BenchEntry entry, AgentCase run, int repeat, BenchReport report) {
        AgentCase prepared = prepare(entry, run);
        CaseRun ran = entry.runner() == BenchEntry.Runner.PASS ? this.pass.run(entry, prepared)
                : this.improvement.run(entry, prepared, live());
        CaseChecks.Result checked = CaseChecks.check(entry, ran, leftovers(entry, run));
        List<CaseChecks.Check> extra = extraChecks(entry, run);
        if (!extra.isEmpty()) {
            List<CaseChecks.Check> all = new ArrayList<>(checked.checks());
            all.addAll(extra);
            checked = new CaseChecks.Result(ran, all);
        }
        report.add(entry, new BenchReport.Row(checked, repeat, factCheck(entry, ran).orElse(null)));
        if (live() && Boolean.getBoolean("bench.record") && checked.passed()) {
            Recordings.write(Recordings.SOURCES, entry, run, ran, suite());
        }
        CaseChecks.Result result = checked;
        if (live()) {
            assertTrue(result.hardPassed(), () -> run.source() + " failed hard checks:\n" + result.describe());
        }
        else {
            assertTrue(result.passed(), () -> run.source() + " failed:\n" + result.describe());
        }
    }

    private void floors(BenchEntry entry, BenchReport report) {
        Path written = report.write(entry);
        if (!live()) {
            return;
        }
        List<String> missed = report.shares(entry).stream().filter(share -> !share.met())
                .map(share -> "%s passed %d of %d (%.2f), under its floor %s".formatted(share.label(), share.passed(),
                        share.runs(), share.share(), share.floor()))
                .toList();
        assertTrue(missed.isEmpty(), () -> entry.id() + " missed its floors: " + missed + "; see " + written);
    }

    /** The anchors and their variants this run takes: live suites leave out offline-only cases. */
    private List<AgentCase> cases(BenchEntry entry, long seed) {
        List<AgentCase> all = new ArrayList<>(entry.cases());
        all.addAll(CaseVariants.expand(entry.manifest(), entry.cases(), entry.pack(), seed));
        Set<String> wanted = named("bench.cases");
        return all.stream().filter(run -> !live() || run.live())
                .filter(run -> wanted.isEmpty() || wanted.contains(run.id()) || wanted.contains(run.anchor())
                        || wanted.contains(run.label()))
                .toList();
    }

    private static boolean selected(BenchEntry entry) {
        Set<String> wanted = named("bench.agent");
        return wanted.isEmpty() || wanted.contains(entry.id().value());
    }

    private static Set<String> named(String property) {
        String value = System.getProperty(property, "");
        return Arrays.stream(value.split(",")).map(String::strip).filter(name -> !name.isEmpty())
                .collect(Collectors.toSet());
    }

    /**
     * The fact checker's view of a live output against what the case gave the agent, when
     * {@code -Dbench.factcheck} names an Ollama model. It is reported, not gated.
     */
    private Optional<String> factCheck(BenchEntry entry, CaseRun run) {
        String model = System.getProperty("bench.factcheck", "");
        if (!live() || model.isBlank() || run.output().isMissingNode()) {
            return Optional.empty();
        }
        OllamaChatModel chat = OllamaChatModel.builder()
                .ollamaApi(OllamaApi.builder().baseUrl(this.ollama).build())
                .options(OllamaChatOptions.builder().model(model).build())
                .build();
        StringBuilder context = new StringBuilder(run.source().input().toString());
        run.source().mcp().values().forEach(answers -> answers.values().forEach(answer -> context.append('\n')
                .append(answer)));
        run.source().longTerm().forEach(fact -> context.append('\n').append(fact.text()));
        try {
            FactCheckingEvaluator evaluator = FactCheckingEvaluator.builder(ChatClient.builder(chat)
                    .defaultOptions(OllamaChatOptions.builder().model(model))).build();
            EvaluationResponse response = evaluator.evaluate(new EvaluationRequest(
                    List.of(new Document(context.toString())), run.output().toString()));
            return Optional.of(response.isPass() ? "supported" : "unsupported");
        }
        catch (RuntimeException ex) {
            return Optional.of("not checked: " + ex.getClass().getSimpleName());
        }
    }
}
