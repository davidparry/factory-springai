package com.davidparry.factory.adapter.agent;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.adapter.readiness.ArchitectureMemory;
import com.davidparry.factory.adapter.readiness.SpecMemory;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.StepFailureException;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.delivery.DeliveryEvidence;
import com.davidparry.factory.domain.delivery.DevelopmentDraft;
import com.davidparry.factory.domain.delivery.RequirementRevision;
import com.davidparry.factory.domain.memory.BoardView;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.testing.ProjectFacts;
import com.davidparry.factory.domain.testing.SpecRequirement;
import com.davidparry.factory.domain.testing.TestRun;
import com.davidparry.factory.testsupport.JsonFixtures;
import com.davidparry.factory.testsupport.RecordingAgentObserver;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.spec.McpSchema.CallToolRequest;
import io.modelcontextprotocol.spec.McpSchema.CallToolResult;
import io.modelcontextprotocol.spec.McpSchema.TextContent;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

class CheckoutDeliveryTest {

    private static final WorkId WORK = new WorkId("a-delivery");

    private static final StepKey DEVELOPMENT = StepKey.of(AgentId.DEVELOPMENT_IMPLEMENT, 1);

    private static final StepKey MARK = StepKey.of(AgentId.ARCHITECTURE_DELIVERY_REVIEW, 1);

    private static final String SOURCE = "src/main/java/example/Cart.java";

    private static final String NEW_SOURCE = "src/main/java/example/Price.java";

    private static final String CATALOG = "requirements/requirements.json";

    private static final String INCLUDED = "requirements/features/refunds.json";

    private static final String LEAF = "requirements/empty.json";

    private static final String BEFORE = "class Cart { /* stub */ }\n";

    private static final String AFTER = "class Cart { int price() { return 100; } }\n";

    private static final String OLD_CRITERION = "Checkout returns a receipt.";

    private static final String NEW_CRITERION = "Checkout returns an itemized receipt.";

    private static final String ROOT_JSON = """
            {"project":"shop","includes":["features/refunds.json"],"requirements":[
              {"id":"ASK-001","type":"ask_requirement","title":"Checkout","derived":["REQ-001"],
                "decomposition":{"confirmed":true,"ready":true}}]}
            """;

    private static final String CHILD_JSON = """
            {"includes":["../empty.json"],"requirements":[
              {"id":"REQ-001","title":"Check out","story":"Receive a receipt","status":"pending",
                "acceptanceCriteria":["%s"]}]}
            """.formatted(OLD_CRITERION);

    private static final String LEAF_JSON = "{\"requirements\":[]}\n";

    private static final ProjectFacts.Unit ROOT = new ProjectFacts.Unit(".", "maven", List.of("java"),
            new ProjectFacts.Build("pom.xml", "mvn", true, List.of()), "", List.of(), List.of(), List.of(),
            new ProjectFacts.Layout(List.of("src/main/java"), List.of("src/test/java"), List.of("src/test/resources"),
                    "src/test/resources/features", ""), List.of(), List.of(), true);

    private static final ProjectFacts.Unit MODULE = new ProjectFacts.Unit("module", "maven", List.of("java"),
            new ProjectFacts.Build("module/pom.xml", "mvn", true, List.of()), "", List.of(), List.of(), List.of(),
            new ProjectFacts.Layout(List.of("module/src/main/java"), List.of(), List.of(), "", ""),
            List.of(), List.of(), true);

    @TempDir
    private Path sandbox;

    private final InMemoryMemoryStore memory = new InMemoryMemoryStore(Clock.systemUTC());

    private final RecordingAgentObserver observer = new RecordingAgentObserver();

    private final List<CallToolRequest> calls = new ArrayList<>();

    @BeforeEach
    void scopedCheckouts() throws IOException {
        facts("shop", "library");
        for (String repo : List.of("shop", "library")) {
            put(repo, CATALOG, ROOT_JSON);
            put(repo, INCLUDED, CHILD_JSON);
            put(repo, LEAF, LEAF_JSON);
            put(repo, "pom.xml", "<project/>");
            put(repo, SOURCE, BEFORE);
            TestRun red = new TestRun(repo, ".", TestRun.RED, TestRun.FAILED, true, 1, 1, 1, 0, 0, List.of(), "");
            this.memory.append(WORK, this.memory.head(WORK), Producer.source("test"),
                    List.of(JsonFixtures.codec().entry(MemoryId.TEST_RUNS, red)));
        }
    }

    @Test
    void replacesAndCreatesFilesFromObservedContentAndCanRestoreAfterRestart() throws IOException {
        CheckoutSessions sessions = sessions();
        String before = sessions.deliveryFingerprint(board());
        sessions.beginTests(board(), DEVELOPMENT);

        DeliveryEvidence evidence = sessions.applyDelivery(board(), draft(
                edit("shop", ".", SOURCE, AFTER), edit("library", ".", NEW_SOURCE, "class Price {}\n")));

        assertThat(evidence.changes()).containsExactly(
                new DeliveryEvidence.Change("shop", ".", SOURCE, BEFORE, AFTER, List.of("REQ-001")),
                new DeliveryEvidence.Change("library", ".", NEW_SOURCE, null, "class Price {}\n", List.of("REQ-001")));
        assertThat(evidence.fingerprint()).isEqualTo(sessions.deliveryFingerprint(board())).isNotEqualTo(before);
        assertThat(Files.readString(file("shop", SOURCE))).isEqualTo(AFTER);

        sessions().takeBack(board(), DEVELOPMENT);
        assertThat(Files.readString(file("shop", SOURCE))).isEqualTo(BEFORE);
        assertThat(file("library", NEW_SOURCE)).doesNotExist();
        assertThat(sessions.deliveryFingerprint(board())).isEqualTo(before);
    }

    @ParameterizedTest
    @ValueSource(strings = {"src/test/java/Cart.java", "src/test/resources/features/Cart.java", "requirements/Cart.java",
            "design/Cart.java", "src/main/java/Cart.kt", "src/main/java/.java", "src/main/java/.git/Cart.java",
            "src/main/java/../java/Cart.java", "src/main/java//Cart.java", "src/main/java/Cart.java/",
            "/src/main/java/Cart.java", "src\\main\\java\\Cart.java", "C:/src/main/java/Cart.java",
            "src/main/java/Cart\u0000.java", "src/main/java", "module/src/main/java/Cart.java", ""})
    void refusesPathsOutsideTheNamedProductionRoot(String path) {
        CheckoutSessions sessions = sessions();
        sessions.beginTests(board(), DEVELOPMENT);
        assertThatThrownBy(() -> sessions.applyDelivery(board(), draft(edit("shop", ".", path, AFTER))))
                .isInstanceOf(StepFailureException.class).hasMessageContaining("delivery path");
    }

    @Test
    void refusesMissingJournalUnknownUnitsDuplicateEditsEmptyEditsAndNoOps() throws IOException {
        CheckoutSessions sessions = sessions();
        assertThatThrownBy(() -> sessions.applyDelivery(board(), draft(edit("shop", ".", SOURCE, AFTER))))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("No testing step began");
        sessions.beginTests(board(), DEVELOPMENT);
        assertThatThrownBy(() -> sessions.applyDelivery(board(), draft(edit("shop", "unknown", SOURCE, AFTER))))
                .isInstanceOf(StepFailureException.class).hasMessageContaining("inspected checkout");
        assertThatThrownBy(() -> sessions.applyDelivery(board(), draft(edit("", ".", SOURCE, AFTER))))
                .isInstanceOf(StepFailureException.class).hasMessageContaining("inspected checkout");
        assertThatThrownBy(() -> sessions.applyDelivery(board(), draft(edit("shop", "module", "module/" + SOURCE, AFTER))))
                .isInstanceOf(StepFailureException.class).hasMessageContaining("no observed RED run");
        assertThatThrownBy(() -> sessions.applyDelivery(board(), draft(edit("shop", ".", SOURCE, AFTER),
                edit("shop", ".", SOURCE, BEFORE))))
                .isInstanceOf(StepFailureException.class).hasMessageContaining("duplicated");
        assertThatThrownBy(() -> sessions.applyDelivery(board(), draft()))
                .isInstanceOf(StepFailureException.class).hasMessageContaining("did not propose");
        DevelopmentDraft blocked = new DevelopmentDraft(List.of(edit("shop", ".", SOURCE, AFTER)),
                new DevelopmentDraft.Blocker(DevelopmentDraft.Target.TEST, "shop", "CartTest.java", "A test blocks"),
                null);
        assertThatThrownBy(() -> sessions.applyDelivery(board(), blocked))
                .isInstanceOf(StepFailureException.class).hasMessageContaining("blocked delivery");
        assertThatThrownBy(() -> sessions.applyDelivery(board(), draft(edit("shop", ".", SOURCE, null))))
                .isInstanceOf(StepFailureException.class).hasMessageContaining("lacks replacement");
        assertThatThrownBy(() -> sessions.applyDelivery(board(), draft(edit("shop", ".", SOURCE, AFTER),
                edit("library", ".", SOURCE, BEFORE))))
                .isInstanceOf(StepFailureException.class).hasMessageContaining("does not change");
        assertThat(Files.readString(file("shop", SOURCE))).isEqualTo(BEFORE);
    }

    @ParameterizedTest
    @CsvSource({ TestRun.BASELINE + ", " + TestRun.FAILED + ", true",
            TestRun.RED + ", " + TestRun.PASSED + ", true", TestRun.RED + ", " + TestRun.FAILED + ", false" })
    void requiresAnObservedRunThatIsRedFailedAndCompiled(String kind, String status, boolean compiled)
            throws IOException {
        String moduleSource = "module/" + SOURCE;
        put("shop", moduleSource, BEFORE);
        int failures = TestRun.FAILED.equals(status) ? 1 : 0;
        TestRun run = new TestRun("shop", "module", kind, status, compiled, failures, 1, failures, 0, 0,
                List.of(), "");
        this.memory.append(WORK, this.memory.head(WORK), Producer.source("test"),
                List.of(JsonFixtures.codec().entry(MemoryId.TEST_RUNS, run)));
        CheckoutSessions sessions = sessions();
        BoardView board = board();
        sessions.beginTests(board, DEVELOPMENT);

        assertThatThrownBy(() -> sessions.applyDelivery(board, draft(edit("shop", "module", moduleSource, AFTER))))
                .isInstanceOf(StepFailureException.class).hasMessageContaining("no observed RED run");
        assertThat(Files.readString(file("shop", moduleSource))).isEqualTo(BEFORE);
    }

    @ParameterizedTest
    @CsvSource({ "'', '.'", "' shop ', '.'", "'shop', ' . '" })
    void refusesRepositoryOrUnitNamesThatOnlyMatchAfterDefaultingOrTrimming(String repo, String unit)
            throws IOException {
        facts("shop");
        BoardView board = board();
        assertThat(ProjectFacts.newest(board).target(repo, unit)).contains(new ProjectFacts.Target("shop", ROOT));
        CheckoutSessions sessions = sessions();
        sessions.beginTests(board, DEVELOPMENT);

        assertThatThrownBy(() -> sessions.applyDelivery(board, draft(edit(repo, unit, SOURCE, AFTER))))
                .isInstanceOf(StepFailureException.class).hasMessageContaining("inspected checkout");
        assertThat(Files.readString(file("shop", SOURCE))).isEqualTo(BEFORE);
    }

    @Test
    void refusesLeafDirectoryAndCheckoutLinksButAtomicallyReplacesAHardLink(@TempDir Path outside) throws IOException {
        CheckoutSessions sessions = sessions();
        sessions.beginTests(board(), DEVELOPMENT);
        Path victim = outside.resolve("Price.java");
        Files.writeString(victim, BEFORE);
        Path link = file("shop", NEW_SOURCE);
        Files.createSymbolicLink(link, victim);
        assertThatThrownBy(() -> sessions.applyDelivery(board(), draft(edit("shop", ".", NEW_SOURCE, AFTER))))
                .isInstanceOf(StepFailureException.class).hasMessageContaining("regular file");
        Files.delete(link);
        Path directoryLink = file("shop", "src/main/java/linked");
        Files.createSymbolicLink(directoryLink, outside);
        assertThatThrownBy(() -> sessions.applyDelivery(board(),
                draft(edit("shop", ".", "src/main/java/linked/Price.java", AFTER))))
                .isInstanceOf(UncheckedIOException.class).hasRootCauseMessage("a checkout path crosses a link or non-directory");
        Files.delete(directoryLink);

        Files.createLink(link, victim);
        sessions.applyDelivery(board(), draft(edit("shop", ".", NEW_SOURCE, AFTER)));
        assertThat(Files.readString(victim)).isEqualTo(BEFORE);
        assertThat(Files.isSameFile(link, victim)).isFalse();
        sessions.takeBack(board(), DEVELOPMENT);
        assertThat(Files.readString(link)).isEqualTo(BEFORE);

        Files.createSymbolicLink(file("linked", ""), outside);
        facts("shop", "linked");
        assertThatThrownBy(() -> sessions.deliveryFingerprint(board())).hasMessageContaining("not a real directory");
    }

    @Test
    void fingerprintSeesWorkingInputsAcrossRepositoriesButNotBuildOutputsOrToolState() throws IOException {
        CheckoutSessions sessions = sessions();
        String pristine = sessions.deliveryFingerprint(board());
        assertThat(pristine).matches("[a-f0-9]{64}");
        put("shop", ".spec/state.json", "GREEN");
        put("shop", ".spec/memory.json", "{}");
        put("shop", ".spec/deps/stamp", "cache");
        put("shop", ".git/config", "private Git state");
        put("shop", "target/classes/Cart.class", "build product");
        put("shop", "module/target/failsafe-reports/TEST-example.xml", "test output");
        put("library", "build/classes/example.class", "build product");
        Files.setLastModifiedTime(file("shop", SOURCE), FileTime.from(1, TimeUnit.SECONDS));
        facts("library", "shop");
        assertThat(sessions.deliveryFingerprint(board())).isEqualTo(pristine);
        for (String input : List.of("pom.xml", CATALOG, INCLUDED, "design/technical-design.md", SOURCE,
                "src/main/java/build/Legitimate.java", "src/test/java/CartTest.java",
                "src/test/resources/features/cart.feature", ".spec/tool-config.toml", "unexpected-write.txt")) {
            put("library", input, "changed");
            String changed = sessions.deliveryFingerprint(board());
            assertThat(changed).as(input).isNotEqualTo(pristine);
            pristine = changed;
        }
        Files.delete(file("library", "unexpected-write.txt"));
        assertThat(sessions.deliveryFingerprint(board())).isNotEqualTo(pristine);
    }

    @Test
    void fingerprintDoesNotFollowLinksOutsideTheWorkingInputs(@TempDir Path outside) throws IOException {
        CheckoutSessions sessions = sessions();
        Path link = file("shop", "cart-link");
        String initial = sessions.deliveryFingerprint(board());
        Files.createSymbolicLink(link, Path.of(SOURCE));
        assertThat(sessions.deliveryFingerprint(board())).isNotEqualTo(initial);
        Files.delete(link);
        Path foreign = outside.resolve("foreign");
        Files.writeString(foreign, "external");
        Files.createSymbolicLink(link, foreign);
        assertThatThrownBy(() -> sessions.deliveryFingerprint(board())).hasMessageContaining("outside the working inputs");
        assertThat(Files.readString(foreign)).isEqualTo("external");
    }

    @Test
    void cannotFingerprintIfTheRequiredDigestIsUnavailable() {
        NoSuchAlgorithmException unavailable = new NoSuchAlgorithmException("unavailable in this test");
        CheckoutSessions sessions = sessions();
        try (var digests = mockStatic(MessageDigest.class)) {
            digests.when(() -> MessageDigest.getInstance("SHA-256")).thenThrow(unavailable);
            assertThatThrownBy(() -> sessions.deliveryFingerprint(board()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("SHA-256 is required for delivery fingerprints")
                    .hasCause(unavailable);
        }
    }

    @Test
    @EnabledOnOs({ OS.LINUX, OS.MAC })
    void fingerprintRefusesASpecialFileWithoutOpeningIt() throws IOException, InterruptedException {
        Process mkfifo = new ProcessBuilder("mkfifo", file("shop", "pipe").toString()).start();
        assertThat(mkfifo.waitFor(5, TimeUnit.SECONDS)).isTrue();
        assertThat(mkfifo.exitValue()).isZero();
        assertThatThrownBy(() -> sessions().deliveryFingerprint(board()))
                .hasMessageContaining("not a regular file or a link");
    }

    @Test
    void anInspectedUnitNamedLikeAnOutputDirectoryStillContributesWorkingInputs() throws IOException {
        ProjectFacts.Unit unit = new ProjectFacts.Unit("build", "maven", List.of("java"),
                new ProjectFacts.Build("build/pom.xml", "mvn", true, List.of()), "", List.of(), List.of(),
                List.of(), ROOT.layout(), List.of(), List.of(), true);
        rememberFacts(new ProjectFacts(List.of(new ProjectFacts.Checkout("shop", "", "", List.of(ROOT, unit), ""))));
        CheckoutSessions sessions = sessions();
        String before = sessions.deliveryFingerprint(board());
        put("shop", "build/target/classes/Cart.class", "generated");
        assertThat(sessions.deliveryFingerprint(board())).isEqualTo(before);
        put("shop", "build/pom.xml", "build input");
        assertThat(sessions.deliveryFingerprint(board())).isNotEqualTo(before);
    }

    @Test
    void missingOrDuplicateCheckoutsAndDanglingLinksCannotProduceEvidence() throws IOException {
        CheckoutSessions sessions = sessions();
        facts("shop", "shop");
        assertThatThrownBy(() -> sessions.deliveryFingerprint(board())).hasMessageContaining("more than once");
        facts("shop/elsewhere");
        assertThatThrownBy(() -> sessions.deliveryFingerprint(board())).hasMessageContaining("one path segment");
        facts("shop");
        Path link = file("shop", "broken-link");
        Files.createSymbolicLink(link, Path.of("missing"));
        assertThatThrownBy(() -> sessions.deliveryFingerprint(board()))
                .isInstanceOf(UncheckedIOException.class).hasMessage("Could not fingerprint the delivery checkouts");
        Files.delete(link);
        Files.move(this.sandbox, this.sandbox.resolveSibling(this.sandbox.getFileName() + "-moved"));
        try {
            assertThatThrownBy(() -> sessions.verifyDelivery(board(), new ProjectFacts.Target("shop", ROOT)))
                    .isInstanceOf(UncheckedIOException.class).hasMessageContaining("delivery verification");
        }
        finally {
            Files.move(this.sandbox.resolveSibling(this.sandbox.getFileName() + "-moved"), this.sandbox);
        }
    }

    @Test
    void refusesDistinctRepositoryNamesResolvingToOneCheckout() throws IOException {
        facts("shop", "SHOP");
        Path root = file("shop", "").toRealPath();
        CheckoutSessions sessions = sessions();
        // Simulate a case-insensitive alias even when the test filesystem is case-sensitive.
        try (var checkout = mockStatic(DeliveryCheckout.class, invocation -> {
            if (invocation.getMethod().getName().equals("root") && "SHOP".equals(invocation.getArgument(2))) {
                return root;
            }
            return invocation.callRealMethod();
        })) {
            assertThatThrownBy(() -> sessions.deliveryFingerprint(board()))
                    .isInstanceOf(StepFailureException.class).hasMessageContaining("more than once");
            checkout.verify(() -> DeliveryCheckout.root(this.sandbox, WORK.value(), "SHOP"));
        }
    }

    @Test
    void aFingerprintFailureAfterWritesRestoresEveryPreparedCheckout(@TempDir Path outside) throws IOException {
        Path foreign = Files.writeString(outside.resolve("foreign"), "external");
        Files.createSymbolicLink(file("shop", "foreign"), foreign);
        CheckoutSessions sessions = sessions();
        sessions.beginTests(board(), DEVELOPMENT);
        assertThatThrownBy(() -> sessions.applyDelivery(board(), draft(edit("shop", ".", SOURCE, AFTER),
                edit("library", ".", NEW_SOURCE, AFTER)))).hasMessageContaining("outside the working inputs");
        assertThat(Files.readString(file("shop", SOURCE))).isEqualTo(BEFORE);
        assertThat(file("library", NEW_SOURCE)).doesNotExist();
    }

    @Test
    void cannotReplaceAFileWhoseOriginalSourceCannotBeDecoded() throws IOException {
        byte[] malformed = { (byte) 0xc3, (byte) 0x28 };
        Path source = Files.write(file("library", SOURCE), malformed);
        CheckoutSessions sessions = sessions();
        sessions.beginTests(board(), DEVELOPMENT);
        assertThatThrownBy(() -> sessions.applyDelivery(board(), draft(edit("shop", ".", SOURCE, AFTER),
                edit("library", ".", SOURCE, AFTER)))).isInstanceOf(UncheckedIOException.class);
        assertThat(Files.readAllBytes(source)).containsExactly(malformed);
        assertThat(Files.readString(file("shop", SOURCE))).isEqualTo(BEFORE);
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void rejectsContentThatDriftsBeforeOrAfterReplacement(boolean afterLibraryWrite) throws IOException {
        CheckoutSessions sessions = sessions();
        sessions.beginTests(board(), DEVELOPMENT);
        Path trigger = file(afterLibraryWrite ? "library" : "shop", "").toRealPath();
        Path librarySource = file("library", SOURCE);
        String otherContent = "class Cart { /* another write */ }\n";
        try (var checkout = mockStatic(DeliveryCheckout.class, invocation -> {
            Object result = invocation.callRealMethod();
            if (invocation.getMethod().getName().equals("replace") && trigger.equals(invocation.getArgument(0))) {
                Files.writeString(librarySource, otherContent);
            }
            return result;
        })) {
            assertThatThrownBy(() -> sessions.applyDelivery(board(), draft(
                    edit("shop", ".", SOURCE, AFTER), edit("library", ".", SOURCE, AFTER))))
                    .isInstanceOf(StepFailureException.class)
                    .hasMessageContaining(afterLibraryWrite ? "does not contain its proposed replacement"
                            : "no longer has its original content");
            checkout.verify(() -> DeliveryCheckout.replace(trigger, Path.of(SOURCE), AFTER));
        }
        assertThat(Files.readString(file("shop", SOURCE))).isEqualTo(BEFORE);
        assertThat(Files.readString(librarySource)).isEqualTo(afterLibraryWrite ? BEFORE : otherContent);
    }

    @Test
    void rollbackDoesNotFollowReplacedDirectoriesAndStillRestoresOtherCheckouts(@TempDir Path outside)
            throws IOException {
        CheckoutSessions sessions = sessions();
        sessions.beginTests(board(), DEVELOPMENT);
        sessions.applyDelivery(board(), draft(edit("shop", ".", SOURCE, AFTER), edit("library", ".", SOURCE, AFTER)));
        Path foreign = Files.writeString(outside.resolve("Cart.java"), "external");
        Path shopFile = file("shop", SOURCE);
        Path parent = shopFile.getParent();
        Path renamed = Files.move(parent, parent.resolveSibling("original"));
        Files.createSymbolicLink(parent, outside);

        assertThatThrownBy(() -> sessions.applyDelivery(board(), draft())).hasMessageContaining("did not propose")
                .satisfies(failure -> assertThat(failure.getSuppressed()).hasSize(1));
        assertThat(Files.readString(foreign)).isEqualTo("external");
        assertThat(Files.readString(file("library", SOURCE))).isEqualTo(BEFORE);
        Files.delete(parent);
        Files.move(renamed, parent);
        sessions.takeBack(board(), DEVELOPMENT);
        assertThat(Files.readString(shopFile)).isEqualTo(BEFORE);
    }

    @Test
    void rollbackReportsFailuresFromBothCheckoutsAndCanBeRetried() throws IOException {
        CheckoutSessions sessions = sessions();
        sessions.beginTests(board(), DEVELOPMENT);
        sessions.applyDelivery(board(), draft(edit("shop", ".", SOURCE, AFTER), edit("library", ".", SOURCE, AFTER)));
        List<Path> parents = List.of(file("shop", SOURCE).getParent(), file("library", SOURCE).getParent());
        for (Path parent : parents) {
            Files.move(parent, parent.resolveSibling("original"));
            Files.writeString(parent, "not a directory");
        }

        assertThatThrownBy(() -> sessions().takeBack(board(), DEVELOPMENT))
                .isInstanceOf(UncheckedIOException.class).hasMessageContaining("shop")
                .satisfies(failure -> {
                    assertThat(failure.getSuppressed()).hasSize(1);
                    assertThat(failure.getSuppressed()[0]).isInstanceOf(UncheckedIOException.class)
                            .hasMessageContaining("library");
                });
        for (Path parent : parents) {
            assertThat(Files.readString(parent)).isEqualTo("not a directory");
            Files.delete(parent);
            Files.move(parent.resolveSibling("original"), parent);
        }
        sessions().takeBack(board(), DEVELOPMENT);
        assertThat(Files.readString(file("shop", SOURCE))).isEqualTo(BEFORE);
        assertThat(Files.readString(file("library", SOURCE))).isEqualTo(BEFORE);
    }

    @Test
    void aReplacedJournalDirectoryCannotRedirectRollback(@TempDir Path outside) throws IOException {
        Path victim = Files.writeString(outside.resolve("must-survive"), "external");
        Path journals = this.sandbox.resolve(WORK.value()).resolve(CheckoutSessions.JOURNALS);
        Files.createSymbolicLink(journals, outside);
        assertThatThrownBy(() -> sessions().takeBack(board(), DEVELOPMENT))
                .isInstanceOf(UncheckedIOException.class).hasMessage("Could not access the checkout journal");
        assertThat(Files.readString(victim)).isEqualTo("external");
    }

    @Test
    void fullVerificationIsTracedAndTheFingerprintExposesSideEffectsFromTheBuild() throws IOException {
        CheckoutSessions sessions = sessions(root -> server(call -> {
            assertThat(call.name()).isEqualTo("run_tests");
            assertThat(call.arguments()).isEqualTo(Map.of("unit", ".", "verify", true));
            put("library", "unexpected-build-write.txt", "a different checkout");
            return ok("""
                    {"status":"passed","compiled":true,"exitCode":0,"tests":3,"skipped":1,
                      "outcomes":[{"test":"DiagnosticSuite > duplicate","outcome":"passed"},
                                  {"test":"CartTest > skipped","outcome":"skipped"}],
                      "passedTests":["CartTest > checkout"]}
                    """);
        }));
        String before = sessions.deliveryFingerprint(board());
        assertThat(sessions.verifyDelivery(board(), new ProjectFacts.Target("shop", ROOT)))
                .isEqualTo(new TestRun("shop", ".", TestRun.BUILD, TestRun.PASSED, true, 0, 3, 0, 0, 1, List.of(
                        new TestRun.Outcome("CartTest > skipped", "skipped", "", "", ""),
                        new TestRun.Outcome("CartTest > checkout", TestRun.PASSED, "", "", "")), ""));
        assertThat(sessions.deliveryFingerprint(board())).isNotEqualTo(before);
        assertThat(this.observer.mcpCalls()).containsExactly("build.check/run_tests/traced");
    }

    @Test
    void verificationCannotSucceedWhenNoServerRunsItOrTheServerRefuses() {
        ProjectFacts.Target target = new ProjectFacts.Target("shop", ROOT);
        assertThat(sessions().verifyDelivery(board(), target)).isEqualTo(TestRun.unverified("shop", ".", TestRun.BUILD,
                List.of("its spec server did not start")));
        CheckoutSessions sessions = sessions(root -> server(call -> refused("verification refused")));
        assertThatThrownBy(() -> sessions.verifyDelivery(board(), target)).isInstanceOf(StepFailureException.class)
                .hasMessageContaining("verification refused");
    }

    @Test
    void revisesCriteriaThroughTheSpecServerAndJournalsTheReopenedCatalog() throws IOException {
        BoardView board = withRecordedAsk();
        CheckoutSessions sessions = revisionSession(true, true);
        assertThat(sessions.unconfirmed(board)).isEmpty();
        sessions.beginTests(board, DEVELOPMENT);

        sessions.reviseRequirement(board, revision("shop", "REQ-001", NEW_CRITERION));

        assertThat(this.calls).extracting(CallToolRequest::name).containsExactly("requirement_reword", "validate_spec");
        assertThat(this.calls.getFirst().arguments()).isEqualTo(
                Map.of("id", "REQ-001", "acceptance_criteria", List.of(NEW_CRITERION)));
        assertThat(this.observer.mcpCalls()).containsExactly("development.implement/requirement_reword/traced",
                "development.implement/validate_spec/traced");
        assertThat(sessions.written(board)).containsExactly(new SpecRequirement("shop", "REQ-001", "Check out",
                List.of(NEW_CRITERION)));
        assertThat(sessions.unconfirmed(board)).isPresent();
        assertThat(Files.readString(file("shop", LEAF))).isNotEqualTo(LEAF_JSON);
        sessions().takeBack(board, DEVELOPMENT);
        assertUnchangedCatalogs();
        assertThat(sessions.unconfirmed(board)).isEmpty();
    }

    @Test
    void rejectsAnUnrecordedRequirementOrIdenticalCriteriaBeforeRewording() throws IOException {
        BoardView board = withRecordedAsk();
        CheckoutSessions sessions = revisionSession(true, true);
        sessions.beginTests(board, DEVELOPMENT);

        assertThatThrownBy(() -> sessions.reviseRequirement(board, revision("library", "REQ-001", NEW_CRITERION)))
                .isInstanceOf(StepFailureException.class).hasMessageContaining("not part of this run");
        assertThatThrownBy(() -> sessions.reviseRequirement(board, revision("shop", "REQ-002", NEW_CRITERION)))
                .isInstanceOf(StepFailureException.class).hasMessageContaining("not part of this run");
        assertThatThrownBy(() -> sessions.reviseRequirement(board, revision("shop", "REQ-001", OLD_CRITERION)))
                .isInstanceOf(StepFailureException.class).hasMessageContaining("does not change");
        assertThat(this.calls).isEmpty();
        assertUnchangedCatalogs();
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void rollsBackARevisionWhenValidationFailsOrConfirmationDoesNotReopen(boolean valid) throws IOException {
        BoardView board = withRecordedAsk();
        CheckoutSessions sessions = revisionSession(!valid, valid);
        sessions.beginTests(board, DEVELOPMENT);

        assertThatThrownBy(() -> sessions.reviseRequirement(board, revision("shop", "REQ-001", NEW_CRITERION)))
                .isInstanceOf(StepFailureException.class).hasMessageContaining(valid
                        ? "did not reopen its confirmation" : "validate_spec found the revised catalog is invalid");
        assertThat(this.calls).extracting(CallToolRequest::name).containsExactly("requirement_reword", "validate_spec");
        assertUnchangedCatalogs();
        assertThat(sessions.unconfirmed(board)).isEmpty();
    }

    @Test
    void marksOnlyNamedRequirementsAndValidatesAndJournalsEvenEmptyIncludedCatalogs() throws IOException {
        CheckoutSessions sessions = sessions(root -> server(call -> mark(root, call)));
        sessions.beginTests(board(), MARK);

        sessions.markDelivered(board(), List.of(required("shop"), required("library"), required("shop")));

        assertThat(this.calls).extracting(CallToolRequest::name).containsExactly("requirement_mark_implemented",
                "validate_spec", "requirement_mark_implemented", "validate_spec");
        assertThat(this.calls).filteredOn(call -> call.name().equals("requirement_mark_implemented"))
                .extracting(CallToolRequest::arguments).containsOnly(Map.of("id", "REQ-001"));
        assertThat(this.observer.mcpCalls()).allMatch(call -> call.startsWith("architecture.delivery-review/"));
        assertThat(Files.readString(file("library", INCLUDED))).contains("implemented");
        assertThat(Files.readString(file("shop", LEAF))).isNotEqualTo(LEAF_JSON);

        sessions().takeBack(board(), MARK);
        assertUnchangedCatalogs();
    }

    @ParameterizedTest
    @ValueSource(strings = {"refusal", "invalid", "unconfirmed", "missing server"})
    void aLaterCatalogRefusalRestoresEveryCheckout(String mode) throws IOException {
        CheckoutSessions sessions = sessions(root -> {
            if (root.endsWith("library") && mode.equals("missing server")) {
                return null;
            }
            return server(call -> {
                CallToolResult reply = mark(root, call);
                if (root.endsWith("library")) {
                    if (mode.equals("refusal")) {
                        return refused("later mark was refused");
                    }
                    if (mode.equals("invalid") && call.name().equals("validate_spec")) {
                        return ok("{\"valid\":false,\"issues\":[\"later catalog is invalid\"]}");
                    }
                    if (mode.equals("unconfirmed")) {
                        return ok("{\"id\":\"REQ-001\",\"status\":\"pending\",\"written\":false}");
                    }
                }
                return reply;
            });
        });
        sessions.beginTests(board(), MARK);

        assertThatThrownBy(() -> sessions.markDelivered(board(), List.of(required("shop"), required("library"))))
                .isInstanceOf(StepFailureException.class).hasMessageContaining("library");
        assertThat(this.calls).extracting(CallToolRequest::name).startsWith("requirement_mark_implemented", "validate_spec");
        assertUnchangedCatalogs();
    }

    @Test
    void unknownRequirementsAndLinkedCatalogFilesAreNeverSentToMcp() throws IOException {
        CheckoutSessions sessions = sessions(root -> server(call -> mark(root, call)));
        sessions.beginTests(board(), MARK);
        assertThatThrownBy(() -> sessions.markDelivered(board(), List.of(required("other"))))
                .hasMessageContaining("no inspected checkout");
        assertThatThrownBy(() -> sessions.markDelivered(board(), List.of(required("shop"),
                new SpecRequirement("library", "ASK-001", "", List.of())))).hasMessageContaining("actionable");
        Path linked = file("library", LEAF);
        Files.delete(linked);
        Files.createSymbolicLink(linked, Path.of("features/refunds.json"));
        assertThatThrownBy(() -> sessions.markDelivered(board(), List.of(required("shop"), required("library"))))
                .hasMessageContaining("regular file");
        assertThat(this.calls).isEmpty();
        assertThat(Files.readString(file("shop", INCLUDED))).isEqualTo(CHILD_JSON);
    }

    private void assertUnchangedCatalogs() throws IOException {
        for (String repo : List.of("shop", "library")) {
            assertThat(Files.readString(file(repo, CATALOG))).isEqualTo(ROOT_JSON);
            assertThat(Files.readString(file(repo, INCLUDED))).isEqualTo(CHILD_JSON);
            assertThat(Files.readString(file(repo, LEAF))).isEqualTo(LEAF_JSON);
        }
    }

    private CallToolResult mark(Path root, CallToolRequest call) throws IOException {
        if (call.name().equals("validate_spec")) {
            return ok("{\"valid\":true}");
        }
        Files.writeString(root.resolve(INCLUDED), CHILD_JSON.replace("pending", "implemented"));
        Files.writeString(root.resolve(LEAF), LEAF_JSON + "\n");
        return ok("{\"id\":\"REQ-001\",\"status\":\"implemented\",\"written\":true}");
    }

    private BoardView withRecordedAsk() {
        this.memory.append(WORK, this.memory.head(WORK), Producer.source("test"),
                List.of(JsonFixtures.codec().entry(MemoryId.ASKS, "shop ASK-001")));
        return board();
    }

    private CheckoutSessions revisionSession(boolean reopen, boolean valid) {
        return sessions(root -> server(call -> {
            if (call.name().equals("validate_spec")) {
                return ok(valid ? "{\"valid\":true}"
                        : "{\"valid\":false,\"issues\":[\"the revised catalog is invalid\"]}");
            }
            assertThat(call.name()).isEqualTo("requirement_reword");
            Files.writeString(root.resolve(INCLUDED), CHILD_JSON.replace(OLD_CRITERION, NEW_CRITERION));
            Files.writeString(root.resolve(LEAF), LEAF_JSON + "\n");
            if (reopen) {
                Files.writeString(root.resolve(CATALOG), ROOT_JSON.replace("\"confirmed\":true", "\"confirmed\":false"));
            }
            return ok("{\"id\":\"REQ-001\"}");
        }));
    }

    private static RequirementRevision revision(String repo, String id, String criterion) {
        return new RequirementRevision("Correct the receipt requirement", repo, id, List.of(criterion));
    }

    private static SpecRequirement required(String repo) {
        return new SpecRequirement(repo, "REQ-001", "Check out", List.of());
    }

    private void facts(String... repos) {
        rememberFacts(new ProjectFacts(Arrays.stream(repos)
                .map(repo -> new ProjectFacts.Checkout(repo, "", "", List.of(ROOT, MODULE), "")).toList()));
    }

    private void rememberFacts(ProjectFacts facts) {
        this.memory.append(WORK, this.memory.head(WORK), Producer.source("test"),
                List.of(JsonFixtures.codec().entry(MemoryId.PROJECT, facts)));
    }

    private BoardView board() {
        return new BoardView(this.memory, JsonFixtures.codec(), WORK);
    }

    private CheckoutSessions sessions() {
        return sessions(root -> null);
    }

    private CheckoutSessions sessions(SpecSessions.Opener opener) {
        return new CheckoutSessions(List.of(), this.sandbox.toString(), SpecMemory.none(), null,
                ArchitectureMemory.none(), this.observer, 20, SpecSessions.opening(opener, true));
    }

    private McpSyncClient server(Reply reply) {
        McpSyncClient client = SpecSessionsTest.server("run_tests", "requirement_mark_implemented", "requirement_reword",
                "validate_spec");
        when(client.callTool(any(CallToolRequest.class))).thenAnswer(invocation -> {
            CallToolRequest call = invocation.getArgument(0);
            this.calls.add(call);
            return reply.answer(call);
        });
        return client;
    }

    private static CallToolResult ok(String text) {
        return new CallToolResult(List.of(new TextContent(text)), false, null, Map.of());
    }

    private static CallToolResult refused(String text) {
        return new CallToolResult(List.of(new TextContent(text)), true, null, Map.of());
    }

    private static DevelopmentDraft.Edit edit(String repo, String unit, String path, String content) {
        return new DevelopmentDraft.Edit(repo, unit, path, content, List.of("REQ-001"));
    }

    private static DevelopmentDraft draft(DevelopmentDraft.Edit... edits) {
        return new DevelopmentDraft(List.of(edits), null, null);
    }

    private Path file(String repo, String path) {
        return this.sandbox.resolve(WORK.value()).resolve(repo).resolve(path);
    }

    private void put(String repo, String path, String text) throws IOException {
        Path file = file(repo, path);
        Files.createDirectories(file.getParent());
        Files.writeString(file, text);
    }

    @FunctionalInterface
    private interface Reply {

        CallToolResult answer(CallToolRequest request) throws IOException;
    }
}
