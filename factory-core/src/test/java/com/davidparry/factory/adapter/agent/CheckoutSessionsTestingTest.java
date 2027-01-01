package com.davidparry.factory.adapter.agent;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.davidparry.factory.adapter.memory.InMemoryContextLocks;
import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.adapter.memory.InMemoryPropositionRepository;
import com.davidparry.factory.adapter.readiness.ArchitectureMemory;
import com.davidparry.factory.adapter.readiness.ProjectMemory;
import com.davidparry.factory.adapter.readiness.SpecMemory;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.StepFailureException;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.longterm.GateAdmissionPolicy;
import com.davidparry.factory.domain.longterm.LongTermSettings;
import com.davidparry.factory.domain.longterm.MemoryAdmissionService;
import com.davidparry.factory.domain.longterm.Proposition;
import com.davidparry.factory.domain.memory.BoardView;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.readiness.RequirementsProposer;
import com.davidparry.factory.domain.readiness.SpecDocument;
import com.davidparry.factory.domain.testing.ProjectFacts;
import com.davidparry.factory.domain.testing.RedTests;
import com.davidparry.factory.domain.testing.ScenarioDraft;
import com.davidparry.factory.domain.testing.SpecRequirement;
import com.davidparry.factory.domain.testing.TestRun;
import com.davidparry.factory.domain.testing.TestSetupPlan;
import com.davidparry.factory.testsupport.JsonFixtures;
import com.davidparry.factory.testsupport.RecordingAgentObserver;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

class CheckoutSessionsTestingTest {

    private static final WorkId WORK = new WorkId("5f0c3c0e-58a4-4f0e-9d39-2f1b7c3c8e11");

    private static final String URL = "https://github.com/davidparry/petstore-factory";

    private static final String REPOSITORY = "petstore-factory";

    private static final String POM = "<project/>\n";

    private static final String PROPERTIES = "src/test/resources/junit-platform.properties";

    private static final String RUNNER = "src/test/java/com/shop/cucumber/RunCucumberTest.java";

    private static final String CART = "src/test/resources/features/cart.feature";

    private static final String REFUNDS = "src/test/resources/features/refunds.feature";

    private static final String STUB = "src/main/java/com/shop/PriceCalculator.java";

    private static final String TEST = "src/test/java/com/shop/PriceCalculatorTest.java";

    private static final ScenarioDraft.Scenario ADD = new ScenarioDraft.Scenario("REQ-001", 1, "Add an item",
            List.of("Given an empty cart", "When I add a book", "Then the cart holds 1 item"));

    private static final ScenarioDraft.Scenario REFUND = new ScenarioDraft.Scenario("REQ-002", 1, "Refund a book",
            List.of("Given a paid order", "When I refund it", "Then the money is returned"));

    private static final StepKey SETUP = StepKey.of(AgentId.TESTS_SETUP, 1);

    private static final StepKey SCENARIOS = StepKey.of(AgentId.TESTS_SCENARIOS, 1);

    private static final StepKey UNIT = StepKey.of(AgentId.TESTS_UNIT, 1);

    @TempDir
    private Path sandbox;

    private final InMemoryMemoryStore memory = new InMemoryMemoryStore(Clock.systemUTC());

    private final InMemoryPropositionRepository propositions = new InMemoryPropositionRepository();

    private final RecordingAgentObserver observer = new RecordingAgentObserver();

    private final Map<Path, FakeSpecServer> servers = new ConcurrentHashMap<>();

    @BeforeEach
    void aCheckoutWithABuildAndAnEmptyCatalog() throws IOException {
        this.memory.append(WORK, this.memory.head(WORK), Producer.source("requirements-fetcher"),
                List.of(JsonFixtures.codec().entry(MemoryId.REQUIREMENTS, "Use " + URL)));
        write("pom.xml", POM);
        write(PROPERTIES, "junit.jupiter.displayname.generator.default=simple\n");
        write("requirements/requirements.json", "{\"project\":\"petstore-factory\",\"requirements\":[]}");
    }

    @Test
    void eachCheckoutIsInspectedThroughItsServerAndItsFactsArePinnedPerRepository() {
        CheckoutSessions sessions = sessions();

        ProjectFacts facts = sessions.inspect(board());
        record(MemoryId.PROJECT, facts);
        sessions.rememberFacts(board(), facts);

        assertThat(facts.checkouts()).singleElement().satisfies(checkout -> {
            assertThat(checkout.repository()).isEqualTo(REPOSITORY);
            assertThat(checkout.url()).isEqualTo(URL);
            assertThat(checkout.fingerprint()).isEqualTo("f1");
            assertThat(checkout.units()).extracting(ProjectFacts.Unit::id, ProjectFacts.Unit::gaps)
                    .containsExactly(tuple(".", List.of("bdd-missing")));
        });
        assertThat(this.propositions.findBySubject(RequirementsProposer.APPLICATION, ProjectMemory.subject(URL)))
                .extracting(Proposition::text).singleElement().asString()
                .startsWith("How this product builds and tests, read at build fingerprint f1:\nCheckout " + REPOSITORY);
        assertThat(this.observer.mcpCalls()).containsExactly("tests.setup/project_inspect/traced");
    }

    @Test
    void aCheckoutWithoutAServerOrWhoseServerRefusesHasNoUnitsAndSaysWhy() {
        assertThat(sessions(SpecSessions.opening(root -> null, true)).inspect(board()).checkouts())
                .extracting(ProjectFacts.Checkout::note).containsExactly("Not inspected: its spec server did not start");
        assertThat(sessions(SpecSessions.opening(root -> {
            throw new IllegalStateException("The spec MCP server jar is not there.");
        }, true)).inspect(board()).checkouts()).extracting(ProjectFacts.Checkout::note)
                .containsExactly("Not inspected: The spec MCP server jar is not there.");

        server().refuse("project_inspect", "The root holds no build file.");
        assertThat(sessions().inspect(board()).checkouts()).singleElement().satisfies(checkout -> {
            assertThat(checkout.units()).isEmpty();
            assertThat(checkout.url()).isEqualTo(URL);
            assertThat(checkout.note()).isEqualTo("Not inspected: The root holds no build file.");
        });
        assertThat(sessions().inspect(new BoardView(this.memory, JsonFixtures.codec(), new WorkId("no-repository")))
                .checkouts()).isEmpty();
    }

    @Test
    void theRequirementsThisRunWroteAreThoseDerivedFromTheAsksTheCatalogStepRecorded() throws IOException {
        write("requirements/requirements.json", """
                {"project":"petstore-factory","requirements":[
                 {"id":"ASK-001","type":"ask_requirement","title":"Refunds","request":"Refunds are audited.",
                  "derived":["REQ-001","REQ-002"]},
                 {"id":"REQ-001","title":"Audit refunds","parent":"ASK-001","story":"As an auditor, I want it.",
                  "acceptanceCriteria":["Given a refund, when it is audited, then it is logged"]},
                 {"id":"REQ-002","title":"Return the money","parent":"ASK-001","story":"As a buyer, I want it.",
                  "acceptanceCriteria":["Given a paid order, when I refund it, then the money is returned",
                   "Given a refunded order, when I refund it again, then it is refused"]},
                 {"id":"REQ-003","title":"Health","story":"As an operator, I want it.",
                  "acceptanceCriteria":["Given the service, when it is asked, then it answers"]}]}
                """);
        record(MemoryId.ASKS, "petstore-factory ASK-001\nwidget ASK-009");

        assertThat(sessions().written(board())).containsExactly(
                new SpecRequirement(REPOSITORY, "REQ-001", "Audit refunds",
                        List.of("Given a refund, when it is audited, then it is logged")),
                new SpecRequirement(REPOSITORY, "REQ-002", "Return the money",
                        List.of("Given a paid order, when I refund it, then the money is returned",
                                "Given a refunded order, when I refund it again, then it is refused")));
        assertThat(sessions().written(new BoardView(this.memory, JsonFixtures.codec(), new WorkId("no-asks"))))
                .isEmpty();
    }

    @Test
    void aRecipeIsAppliedThroughTheServerAndTakenBackWithEverythingItWrote() throws IOException {
        CheckoutSessions sessions = inspected();
        sessions.beginTests(board(), SETUP);

        List<String> applied = sessions.applySetup(board(), new TestSetupPlan(List.of(
                new TestSetupPlan.Choice("", ".", "maven-cucumber", null, null, "no Cucumber"),
                new TestSetupPlan.Choice(REPOSITORY, ".", "maven-junit-jupiter", null, null, "JUnit is wired"))));

        assertThat(applied).containsExactly("petstore-factory .: maven-cucumber added io.cucumber:cucumber-java (test);"
                + " wrote pom.xml, " + RUNNER + ", " + PROPERTIES, "petstore-factory .: maven-junit-jupiter; nothing changed");
        assertThat(read("pom.xml")).contains("cucumber-java");
        assertThat(this.checkout().resolve(RUNNER)).exists();
        assertThat(journal(SETUP)).as("the journal is kept beside the checkout, not in it").isDirectory();
        sessions.takeBack(board(), SETUP);
        assertThat(read("pom.xml")).isEqualTo(POM);
        assertThat(read(PROPERTIES)).isEqualTo("junit.jupiter.displayname.generator.default=simple\n");
        assertThat(this.checkout().resolve(RUNNER)).doesNotExist();
        assertThat(journal(SETUP)).doesNotExist();
        sessions.takeBack(board(), SETUP);
        assertThat(read("pom.xml")).isEqualTo(POM);
        assertThat(this.observer.mcpCalls()).containsExactly("tests.setup/project_inspect/traced",
                "tests.setup/test_setup_apply/traced", "tests.setup/test_setup_apply/traced");
    }

    @Test
    void aRecipeTheServerRefusesTakesBackWhatTheAttemptWroteAndFailsIt() throws IOException {
        CheckoutSessions sessions = inspected();
        sessions.beginTests(board(), SETUP);

        assertThatThrownBy(() -> sessions.applySetup(board(), new TestSetupPlan(List.of(
                new TestSetupPlan.Choice("", ".", "maven-cucumber", null, null, ""),
                new TestSetupPlan.Choice("", ".", "gradle-cucumber", null, null, "")))))
                .isInstanceOfSatisfying(StepFailureException.class, failure -> {
                    assertThat(failure.failure().reason()).isEqualTo(ReasonCode.SPEC_REFUSED.code());
                    assertThat(failure.failure().detail()).isEqualTo("the spec server refused what the attempt wrote"
                            + " in petstore-factory: No recipe 'gradle-cucumber' for unit .: its maven build takes"
                            + " [maven-junit-jupiter, maven-cucumber].");
                });
        assertThat(read("pom.xml")).isEqualTo(POM);
        assertThat(this.checkout().resolve(RUNNER)).doesNotExist();
        assertThat(journal(SETUP)).doesNotExist();
    }

    @Test
    void anOutputNamingAUnitNoCheckoutHasOrAServerThatIsNotUpFailsTheAttempt() {
        CheckoutSessions sessions = inspected();

        assertThatThrownBy(() -> sessions.applySetup(board(), new TestSetupPlan(List.of(
                new TestSetupPlan.Choice("", "web", "maven-cucumber", null, null, "")))))
                .isInstanceOfSatisfying(StepFailureException.class, failure -> {
                    assertThat(failure.failure().reason()).isEqualTo(ReasonCode.SCHEMA_INVALID.code());
                    assertThat(failure.failure().detail())
                            .isEqualTo("no inspected checkout has the unit the output names");
                });
        record(MemoryId.PROJECT, sessions.inspect(board()));
        CheckoutSessions down = sessions(SpecSessions.opening(root -> null, true));
        RedTests tests = new RedTests(List.of(new RedTests.TestFile("", ".", TEST, "class PriceCalculatorTest {}",
                List.of())), List.of(), null);
        assertThatThrownBy(() -> down.writeTests(board(), tests)).isInstanceOf(IllegalStateException.class)
                .hasMessage("No testing step began on " + WORK.value() + ", so a write there could not be noted.");
        down.beginTests(board(), UNIT);
        assertThatThrownBy(() -> down.writeTests(board(), tests))
                .isInstanceOfSatisfying(StepFailureException.class, failure -> assertThat(failure.failure().detail())
                        .isEqualTo("the spec server refused what the attempt wrote in petstore-factory: its spec server"
                                + " did not start"));
    }

    @Test
    void scenariosGoIntoNewAndExistingFeatureFilesAndTheCatalogIsValidatedAfter() throws IOException {
        write(CART, "Feature: Cart\n");
        CheckoutSessions sessions = inspected();
        FakeSpecServer server = server();
        sessions.beginTests(board(), SCENARIOS);

        sessions.writeScenarios(board(), draft());

        assertThat(read(CART)).startsWith("Feature: Cart\n").contains("@REQ-001", "Scenario: Add an item",
                "    When I add a book");
        assertThat(read(REFUNDS)).startsWith("Feature: Refunds\n").contains("@REQ-002");
        assertThat(server.calls()).extracting(call -> call.substring(0, call.indexOf(' '))).containsExactly(
                "project_inspect", "scenario_add", "feature_create", "scenario_add", "validate_spec");
        sessions.takeBack(board(), SCENARIOS);
        assertThat(read(CART)).isEqualTo("Feature: Cart\n");
        assertThat(this.checkout().resolve(REFUNDS)).doesNotExist();
    }

    @Test
    void aScenarioTheServerRefusesOrACatalogThatNoLongerValidatesTakesTheFeatureFilesBack() {
        CheckoutSessions sessions = inspected();
        FakeSpecServer server = server();
        sessions.beginTests(board(), SCENARIOS);

        server.invalid("REQ-001: no scenario tagged @REQ-001");
        assertThatThrownBy(() -> sessions.writeScenarios(board(), draft()))
                .isInstanceOfSatisfying(StepFailureException.class, failure -> assertThat(failure.failure().detail())
                        .isEqualTo("the spec server refused what the attempt wrote in petstore-factory: validate_spec"
                                + " found REQ-001: no scenario tagged @REQ-001"));
        assertThat(this.checkout().resolve(CART)).doesNotExist();
        assertThat(this.checkout().resolve(REFUNDS)).doesNotExist();

        server.invalid();
        server.refuse("scenario_add", "The scenario \"Refund a book\" is in the file already.");
        assertThatThrownBy(() -> sessions.writeScenarios(board(), draft()))
                .isInstanceOfSatisfying(StepFailureException.class, failure -> assertThat(failure.failure().detail())
                        .isEqualTo("the spec server refused what the attempt wrote in petstore-factory: The scenario"
                                + " \"...\" is in the file already."));
        assertThat(this.checkout().resolve(CART)).doesNotExist();
    }

    @Test
    void theStubsAndThenTheTestsAreWrittenAndEachStepAndRoundIsTakenBackOnItsOwn() throws IOException {
        CheckoutSessions sessions = inspected();
        RedTests tests = new RedTests(List.of(new RedTests.TestFile("", ".", TEST, "class PriceCalculatorTest {}",
                List.of("REQ-001"))), List.of(new RedTests.Stub("", ".", "com.shop.PriceCalculator", "class", List.of(),
                        List.of(), List.of())), null);

        sessions.beginTests(board(), UNIT);
        sessions.writeTests(board(), tests);
        assertThat(read(STUB)).contains("public class PriceCalculator");
        assertThat(read(TEST)).isEqualTo("class PriceCalculatorTest {}");
        assertThat(server().calls()).extracting(call -> call.substring(0, call.indexOf(' ')))
                .endsWith("stub_write", "test_source_write");
        sessions.takeBack(board(), UNIT);
        assertThat(this.checkout().resolve(STUB)).doesNotExist();
        assertThat(this.checkout().resolve(TEST)).doesNotExist();

        sessions.writeTests(board(), tests);
        sessions.beginTests(board(), UNIT);
        assertThat(this.checkout().resolve(STUB)).as("a rerun of the step and round starts from what it first found")
                .doesNotExist();
        sessions.writeTests(board(), tests);
        StepKey next = StepKey.of(AgentId.TESTS_UNIT, 2);
        sessions.beginTests(board(), next);
        sessions.takeBack(board(), next);
        assertThat(this.checkout().resolve(STUB)).as("the next round keeps what the round before wrote").exists();

        sessions.endTests(board());
        assertThat(this.sandbox.resolve(WORK.value()).resolve(CheckoutSessions.JOURNALS)).doesNotExist();
        sessions.takeBack(board(), UNIT);
        assertThat(this.checkout().resolve(STUB)).as("the chain is done, so its writes stay").exists();
        assertThat(this.checkout().resolve(TEST)).exists();
    }

    @Test
    void aStepsJournalOutlivesTheFactorySoARestartedOneTakesTheStepBack() throws IOException {
        String cart = "src/main/java/com/shop/Cart.java";
        String original = "package com.shop;\n\npublic class Cart {\n}\n";
        write(cart, original);
        RedTests tests = new RedTests(List.of(new RedTests.TestFile("", ".", TEST, "class PriceCalculatorTest {}",
                List.of("REQ-001"))), List.of(new RedTests.Stub("", ".", "com.shop.PriceCalculator", "class", List.of(),
                        List.of(), List.of())), List.of(new RedTests.Members("", ".", "com.shop.Cart", List.of(),
                                List.of(new RedTests.Method("count", "int", List.of(), false)))), null);
        CheckoutSessions first = inspected();
        first.beginTests(board(), UNIT);
        first.writeTests(board(), tests);
        assertThat(read(cart)).contains("public int count()");

        CheckoutSessions restarted = sessions();
        restarted.takeBack(board(), UNIT);
        assertThat(read(cart)).isEqualTo(original);
        assertThat(this.checkout().resolve(STUB)).doesNotExist();
        assertThat(this.checkout().resolve(TEST)).doesNotExist();
        assertThat(journal(UNIT)).doesNotExist();
        restarted.takeBack(board(), UNIT);
        assertThat(read(cart)).as("taking a step back twice changes nothing").isEqualTo(original);

        restarted.beginTests(board(), UNIT);
        restarted.writeTests(board(), tests);
        sessions().beginTests(board(), UNIT);
        assertThat(read(cart)).as("a restarted rerun takes back what the attempt before the restart left")
                .isEqualTo(original);
        assertThat(this.checkout().resolve(STUB)).doesNotExist();
    }

    @Test
    void methodsGoOnATypeThatExistsAfterTheStubsAndTakingTheAttemptBackRestoresItsFile() throws IOException {
        String cart = "src/main/java/com/shop/Cart.java";
        String original = "package com.shop;\n\npublic class Cart {\n}\n";
        write(cart, original);
        CheckoutSessions sessions = inspected();
        RedTests tests = new RedTests(List.of(new RedTests.TestFile("", ".", TEST, "class PriceCalculatorTest {}",
                List.of("REQ-001"))), List.of(new RedTests.Stub("", ".", "com.shop.PriceCalculator", "class", List.of(),
                        List.of(), List.of())), List.of(new RedTests.Members("", ".", "com.shop.Cart",
                                List.of("java.util.List"), List.of(new RedTests.Method("count", "int", List.of(),
                                        false)))), null);

        sessions.beginTests(board(), UNIT);
        sessions.writeTests(board(), tests);
        assertThat(read(cart)).contains("public int count() {", "not implemented: Cart.count");
        assertThat(server().calls()).extracting(call -> call.substring(0, call.indexOf(' ')))
                .endsWith("stub_write", "stub_methods_add", "test_source_write");
        assertThat(server().calls()).contains("stub_methods_add {\"imports\":[\"java.util.List\"],\"methods\":"
                + "[{\"name\":\"count\",\"parameters\":[],\"returns\":\"int\",\"static\":false}],\"type\":"
                + "\"com.shop.Cart\",\"unit\":\".\"}");
        sessions.takeBack(board(), UNIT);
        assertThat(read(cart)).isEqualTo(original);
        assertThat(this.checkout().resolve(STUB)).doesNotExist();

        server().refuse("stub_methods_add", cart + ": Cart.count() is declared already or listed twice.");
        assertThatThrownBy(() -> sessions.writeTests(board(), tests))
                .isInstanceOfSatisfying(StepFailureException.class, failure -> assertThat(failure.failure().detail())
                        .isEqualTo("the spec server refused what the attempt wrote in petstore-factory: " + cart
                                + ": Cart.count() is declared already or listed twice."));
        assertThat(this.checkout().resolve(STUB)).doesNotExist();
        assertThat(read(cart)).isEqualTo(original);
    }

    @Test
    void aTestSourceTheServerRefusesTakesBackTheStubsAndLeavesTheFileThatWasThere() throws IOException {
        write(TEST, "class Existing {}");
        CheckoutSessions sessions = inspected();
        sessions.beginTests(board(), UNIT);

        assertThatThrownBy(() -> sessions.writeTests(board(), new RedTests(List.of(new RedTests.TestFile("", ".", TEST,
                "class PriceCalculatorTest {}", List.of("REQ-001"))), List.of(new RedTests.Stub("", ".",
                        "com.shop.PriceCalculator", "class", List.of(), List.of(), List.of())), null)))
                .isInstanceOfSatisfying(StepFailureException.class, failure -> assertThat(failure.failure().detail())
                        .isEqualTo("the spec server refused what the attempt wrote in petstore-factory: " + TEST
                                + " exists already."));
        assertThat(this.checkout().resolve(STUB)).doesNotExist();
        assertThat(read(TEST)).isEqualTo("class Existing {}");
    }

    @Test
    void theUndefinedStepsOfTheDraftsFeaturesAreAskedOncePerUnit() {
        CheckoutSessions sessions = inspected();
        FakeSpecServer server = server();
        server.steps("""
                {"missing":[{"feature":"src/test/resources/features/cart.feature","scenario":"Add an item",
                "step":"I add a book"}],"unreadable":[]}""");
        ScenarioDraft draft = new ScenarioDraft(List.of(
                new ScenarioDraft.Feature("", ".", CART, "Cart", List.of(ADD)),
                new ScenarioDraft.Feature(REPOSITORY, ".", CART, "Cart", List.of()),
                new ScenarioDraft.Feature("", ".", REFUNDS, "Refunds", List.of(REFUND)),
                new ScenarioDraft.Feature("", "web", "web/x.feature", "X", List.of())));

        assertThat(sessions.undefinedSteps(board(), draft)).containsExactly("petstore-factory .: " + CART
                + ", scenario \"Add an item\": no step definition matches \"I add a book\"");
        assertThat(server.calls().getLast()).isEqualTo("step_definitions_find {\"features\":[\"" + CART + "\",\""
                + REFUNDS + "\"],\"unit\":\".\"}");

        server.refuse("step_definitions_find", "Unit . has no Cucumber JVM framework.");
        assertThat(sessions.undefinedSteps(board(), draft))
                .containsExactly("petstore-factory .: Unit . has no Cucumber JVM framework.");
        assertThat(sessions(SpecSessions.opening(root -> null, true)).undefinedSteps(board(), draft))
                .containsExactly("petstore-factory .: its spec server did not start");
        assertThat(sessions.undefinedSteps(board(), new ScenarioDraft(List.of()))).isEmpty();
    }

    @Test
    void aRunGoesThroughTheServerUnderItsStepAndARefusedOneTakesTheAttemptBack() throws IOException {
        CheckoutSessions sessions = inspected();
        ProjectFacts.Target target = ProjectFacts.newest(board()).testable().getFirst();
        FakeSpecServer server = server();
        server.run("""
                {"status":"failed","compiled":true,"exitCode":1,"tests":1,"failures":0,"errors":1,"skipped":0,
                "outcomes":[{"test":"com.shop.PriceCalculatorTest > totals","outcome":"errored",
                "type":"java.lang.UnsupportedOperationException","message":"not implemented: total"}]}""");

        TestRun red = sessions.runTests(board(), target, TestRun.RED);
        TestRun baseline = sessions.runTests(board(), target, TestRun.BASELINE);

        assertThat(red.status()).isEqualTo(TestRun.FAILED);
        assertThat(red.outcomes()).extracting(TestRun.Outcome::type)
                .containsExactly("java.lang.UnsupportedOperationException");
        assertThat(baseline.kind()).isEqualTo(TestRun.BASELINE);
        assertThat(this.observer.mcpCalls()).endsWith("tests.unit/run_tests/traced", "tests.setup/run_tests/traced");

        server.refuse("run_tests", "The tests of unit . did not start: mvnw is not executable");
        assertThatThrownBy(() -> sessions.runTests(board(), target, TestRun.BASELINE))
                .as("a baseline refused before any step began has nothing to take back")
                .isInstanceOf(StepFailureException.class);
        server.allow("run_tests");
        sessions.beginTests(board(), UNIT);
        sessions.writeTests(board(), new RedTests(List.of(), List.of(new RedTests.Stub("", ".",
                "com.shop.PriceCalculator", "class", List.of(), List.of(), List.of())), null));
        server.refuse("run_tests", "The tests of unit . did not start: mvnw is not executable");
        assertThatThrownBy(() -> sessions.runTests(board(), target, TestRun.RED))
                .isInstanceOfSatisfying(StepFailureException.class, failure -> assertThat(failure.failure().detail())
                        .isEqualTo("the spec server refused what the attempt wrote in petstore-factory: The tests of"
                                + " unit . did not start: mvnw is not executable"));
        assertThat(this.checkout().resolve(STUB)).doesNotExist();

        assertThat(sessions(SpecSessions.opening(root -> null, true)).runTests(board(), target, TestRun.SETUP))
                .isEqualTo(TestRun.unverified(REPOSITORY, ".", TestRun.SETUP,
                        List.of("its spec server did not start")));
    }

    @Test
    void aTypeExistsWhenItsSourceIsAFileUnderOneOfTheUnitsProductionRoots() throws IOException {
        write("src/main/java/com/shop/Cart.java", "package com.shop;\n\npublic class Cart {\n}\n");
        write("src/main/java/com/shop/Ledger.java/README", "a directory named like a source");
        Path outside = this.sandbox.resolve(WORK.value()).resolve("com/shop/Outside.java");
        Files.createDirectories(outside.getParent());
        Files.writeString(outside, "class Outside {}");
        CheckoutSessions sessions = inspected();
        ProjectFacts.Target target = ProjectFacts.newest(board()).testable().getFirst();
        ProjectFacts.Unit unit = target.unit();
        ProjectFacts.Target escaping = new ProjectFacts.Target(REPOSITORY, new ProjectFacts.Unit(unit.id(),
                unit.ecosystem(), unit.languages(), unit.build(), unit.basePackage(), unit.productionTypes(),
                unit.testTypes(), unit.frameworks(), new ProjectFacts.Layout(List.of("..", "src/main/java"), List.of(),
                        List.of(), "", ""), unit.gaps(), unit.recipes(), true));

        assertThat(sessions.typeExists(board(), target, "com.shop.Cart")).isTrue();
        assertThat(sessions.typeExists(board(), target, "com.shop.Basket")).isFalse();
        assertThat(sessions.typeExists(board(), target, "com.shop.Ledger")).as("a directory is no source").isFalse();
        assertThat(sessions.typeExists(board(), escaping, "com.shop.Outside")).as("a root outside the checkout")
                .isFalse();
        assertThat(sessions.typeExists(board(), escaping, "com.shop.Cart")).isTrue();
    }

    @Test
    void theReviewsOutlineComesFromTheUnitsServerAndOneItCannotHaveSaysWhy() {
        CheckoutSessions sessions = inspected();
        ProjectFacts.Target target = ProjectFacts.newest(board()).testable().getFirst();
        FakeSpecServer server = server();
        String outline = "{\"unit\":\".\",\"conventions\":{\"java\":[\"one public type per file\"]},\"files\":"
                + "[{\"path\":\"src/main/java/com/shop/Cart.java\",\"language\":\"java\",\"types\":[\"Cart\"]}],"
                + "\"omitted\":0}";
        server.outline(outline);

        assertThat(sessions.outline(board(), target, List.of("com.shop"), List.of("com.shop.Cart"))).isEqualTo(outline);
        assertThat(server.calls()).last()
                .isEqualTo("source_outline {\"packages\":[\"com.shop\"],\"types\":[\"com.shop.Cart\"],\"unit\":\".\"}");
        assertThat(this.observer.mcpCalls()).last().isEqualTo("architecture.review/source_outline/traced");

        server.refuse("source_outline", "Unit . has no package com.nothing.");
        assertThat(sessions.outline(board(), target, List.of("com.nothing"), List.of()))
                .isEqualTo("Unit . has no package com.nothing.");
        assertThat(sessions(SpecSessions.opening(root -> null, true)).outline(board(), target, List.of("com.shop"),
                List.of())).isEqualTo("its spec server did not start");
    }

    @Test
    void whatTheReviewFoundEndsTheTechnicalDesignInPlaceOfTheSectionAnEarlierCallWrote() throws IOException {
        CheckoutSessions sessions = sessions();
        Path design = this.checkout().resolve("design/technical-design.md");

        sessions.recordReview(board(), List.of("Design round 1: a"));
        assertThat(design).as("a checkout the design step wrote nothing in is left alone").doesNotExist();

        write("design/technical-design.md", "# Technical design\n\nThe cart totals its items.\n\n");
        sessions.recordReview(board(), List.of("Design round 1: a"));
        sessions.recordReview(board(), List.of("Design round 1: a", "Design round 2, let stand by a person: b",
                "Test round 1: c"));
        assertThat(read("design/technical-design.md")).isEqualTo("""
                # Technical design

                The cart totals its items.

                ## Architecture review

                What the architecture reviews found before they approved the design and the tests. Each finding was \
                changed in the round that followed, unless a person let it stand:

                - Design round 1: a
                - Design round 2, let stand by a person: b
                - Test round 1: c
                """);

        Files.write(design, new byte[] { (byte) 0xC3, (byte) 0x28 });
        assertThatThrownBy(() -> sessions.recordReview(board(), List.of("Test round 1: a")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Could not write the architecture review into " + design);
    }

    @Test
    void theTestingAgentsAreGivenTheReadsAndNoWrite() {
        CheckoutSessions sessions = new CheckoutSessions(List.of(CheckoutSessionsTest.gitThatClones()),
                this.sandbox.toString(), SpecMemory.none(), null, ArchitectureMemory.none(), this.observer,
                SpecDocument.MAX_PER_FILE, specSessions());

        assertThat(sessions.prepare(board())).isEmpty();
        for (AgentId reader : List.of(AgentId.TESTS_UNIT, AgentId.ARCHITECTURE_REVIEW, AgentId.ARCHITECTURE_DESIGN_REVIEW)) {
            assertThat(sessions.forAgent(reader, WORK)).extracting(tool -> tool.getToolDefinition().name())
                    .as(reader.value())
                    .containsExactly("list_requirements", "get_requirement", "validate_spec", "refine_requirement",
                            "project_inspect", "step_definitions_find", "source_outline", "source_read");
        }
        assertThat(sessions.forAgent(AgentId.TESTS_SCENARIOS, WORK)).extracting(tool -> tool.getToolDefinition().name())
                .doesNotContain("source_outline", "source_read", "stub_methods_add");
        assertThat(sessions.forAgent(AgentId.DESIGN_TECHNICAL, WORK)).extracting(tool -> tool.getToolDefinition().name())
                .contains("list_requirements").doesNotContain("requirement_create", "project_inspect",
                        "step_definitions_find", "source_outline");
        assertThat(sessions.forAgent(AgentId.ARCHITECTURE_SURVEY, WORK)).isEmpty();
        assertThat(sessions.forAgent(AgentId.SECURITY_REVIEW, WORK)).extracting(tool -> tool.getToolDefinition().name())
                .contains("list_requirements", "project_inspect", "source_outline", "source_read", "security_inspect");
        assertThat(sessions.forAgent(AgentId.ARCHITECTURE_DELIVERY_REVIEW, WORK))
                .extracting(tool -> tool.getToolDefinition().name()).doesNotContain("security_inspect");
        assertThat(sessions.forAgent(AgentId.QUALITY_JUDGE, WORK)).isEmpty();
        assertThat(sessions.forAgent(AgentId.ARCHITECTURE_SELECT, WORK)).isEmpty();
    }

    @Test
    void securityEvidenceReadsEachCheckoutAndNotesAMissingServerOrARefusal() {
        CheckoutSessions sessions = sessions();
        server().security("""
                {"summary":"Scanned 2 files. Found 1 findings (1 critical, 0 high, 0 medium, 0 info).",
                "findings":[{"area":"secrets","severity":"critical","title":"Private key in source",
                "evidence":"id_rsa","remediation":"Remove the private key from the repository and rotate it."}]}
                """);

        var evidence = sessions.securityEvidence(board());

        assertThat(evidence.summary()).contains(REPOSITORY).contains("Scanned 2 files");
        assertThat(evidence.findings()).singleElement().satisfies(finding -> {
            assertThat(finding.area()).isEqualTo("secrets");
            assertThat(finding.severity()).isEqualTo("critical");
            assertThat(finding.evidence()).isEqualTo(REPOSITORY + ": id_rsa");
        });
        assertThat(this.observer.mcpCalls()).contains("security.review/security_inspect/traced");

        server().refuse("security_inspect", "The scan was refused.");
        assertThat(sessions.securityEvidence(board()).summary()).contains("Not scanned: The scan was refused.");
        assertThat(sessions(SpecSessions.opening(root -> null, true)).securityEvidence(board()).summary())
                .contains("Not scanned:");
        assertThat(sessions(SpecSessions.opening(root -> null, false)).securityEvidence(board()).summary())
                .contains("its spec server did not start");
        assertThat(sessions.securityEvidence(new BoardView(this.memory, JsonFixtures.codec(), new WorkId("no-repository")))
                .findings()).isEmpty();
    }

    private static ScenarioDraft draft() {
        return new ScenarioDraft(List.of(new ScenarioDraft.Feature("", ".", CART, "Cart", List.of(ADD)),
                new ScenarioDraft.Feature("", ".", REFUNDS, "Refunds", List.of(REFUND))));
    }

    /** Sessions whose checkout's facts are on the board, as the setup step records them. */
    private CheckoutSessions inspected() {
        CheckoutSessions sessions = sessions();
        record(MemoryId.PROJECT, sessions.inspect(board()));
        return sessions;
    }

    private CheckoutSessions sessions() {
        return sessions(specSessions());
    }

    private SpecSessions specSessions() {
        return SpecSessions.opening(root -> this.servers.computeIfAbsent(root, FakeSpecServer::new).client(), true);
    }

    private CheckoutSessions sessions(SpecSessions spec) {
        return new CheckoutSessions(List.of(), this.sandbox.toString(), SpecMemory.none(), null,
                ArchitectureMemory.none(), this.observer, SpecDocument.MAX_PER_FILE, spec,
                new ProjectMemory(this.propositions, new MemoryAdmissionService(this.propositions,
                        new GateAdmissionPolicy(LongTermSettings.defaults()), new InMemoryContextLocks()),
                        Clock.systemUTC()));
    }

    private FakeSpecServer server() {
        return this.servers.computeIfAbsent(this.checkout(), FakeSpecServer::new);
    }

    private Path checkout() {
        return this.sandbox.resolve(WORK.value()).resolve(REPOSITORY);
    }

    private Path journal(StepKey step) {
        return this.sandbox.resolve(WORK.value()).resolve(CheckoutSessions.JOURNALS)
                .resolve(step.value().replace('#', '_')).resolve(REPOSITORY);
    }

    private BoardView board() {
        return new BoardView(this.memory, JsonFixtures.codec(), WORK);
    }

    private void record(MemoryId slice, Object value) {
        this.memory.append(WORK, this.memory.head(WORK), Producer.source("run-coordinator"),
                List.of(JsonFixtures.codec().entry(slice, value)));
    }

    private void write(String path, String content) throws IOException {
        Path file = this.checkout().resolve(path);
        Files.createDirectories(file.getParent());
        Files.writeString(file, content);
    }

    private String read(String path) throws IOException {
        return Files.readString(this.checkout().resolve(path));
    }
}
