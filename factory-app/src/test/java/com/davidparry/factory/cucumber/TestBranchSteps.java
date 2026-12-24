package com.davidparry.factory.cucumber;

import java.util.List;
import java.util.Map;

import io.cucumber.java.Before;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import tools.jackson.databind.json.JsonMapper;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.StepAttempt;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.memory.MemoryCodec;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.run.RecordedAttempt;
import com.davidparry.factory.domain.run.RunBoard;
import com.davidparry.factory.domain.testing.ProjectFacts;
import com.davidparry.factory.domain.testing.RedTests;
import com.davidparry.factory.domain.testing.ScenarioDraft;
import com.davidparry.factory.domain.testing.SpecRequirement;
import com.davidparry.factory.domain.testing.TestRun;
import com.davidparry.factory.domain.testing.TestSetupPlan;
import com.davidparry.factory.testsupport.ScriptedChatModel;
import com.davidparry.factory.testsupport.ScriptedCheckout;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The test branch after the technical design, on a petstore checkout the scenario scripts: its facts
 * before and after setup, the requirement the run wrote, and each test run. The testing agents' and the
 * review's replies are queued after the design branch's, since one model answers each role in the order
 * it is asked.
 */
public class TestBranchSteps {

    private static final String REPOSITORY = "petstore";

    private static final String STUB = "com.shop.petstore.adoption.Adoptions";

    private static final String BEFORE_SETUP = """
            {"checkouts":[{"repository":"petstore","url":"https://github.com/davidparry/petstore-factory",
             "fingerprint":"a1b2c3d4e5f60718","units":[{"id":".","ecosystem":"maven","languages":["java"],
             "build":{"file":"pom.xml","launcher":"./mvnw","runnable":true,"missing":[]},
             "basePackage":"com.shop.petstore","productionTypes":["com.shop.petstore.pet.Pet"],"testTypes":[],
             "frameworks":[{"id":"spring-boot","kind":"platform","wired":true,
              "evidence":["parent org.springframework.boot:spring-boot-starter-parent"]}],
             "layout":{"production":["src/main/java"],"tests":["src/test/java"],"testResources":["src/test/resources"],
              "features":"src/test/resources/features","glue":""},
             "gaps":["unit-missing","bdd-missing"],"recipes":["maven-junit-jupiter","maven-cucumber"],
             "testable":true}],"note":""}]}
            """;

    private static final String AFTER_SETUP = """
            {"checkouts":[{"repository":"petstore","url":"https://github.com/davidparry/petstore-factory",
             "fingerprint":"f0e1d2c3b4a59687","units":[{"id":".","ecosystem":"maven","languages":["java"],
             "build":{"file":"pom.xml","launcher":"./mvnw","runnable":true,"missing":[]},
             "basePackage":"com.shop.petstore","productionTypes":["com.shop.petstore.pet.Pet"],
             "testTypes":["com.shop.petstore.cucumber.RunCucumberTest"],
             "frameworks":[{"id":"spring-boot","kind":"platform","wired":true,
              "evidence":["parent org.springframework.boot:spring-boot-starter-parent"]},
              {"id":"junit-jupiter","kind":"unit","wired":true,"evidence":["org.junit.jupiter:junit-jupiter"]},
              {"id":"cucumber-jvm","kind":"bdd","wired":true,"evidence":["io.cucumber:cucumber-junit-platform-engine"]}],
             "layout":{"production":["src/main/java"],"tests":["src/test/java"],"testResources":["src/test/resources"],
              "features":"src/test/resources/features","glue":"com.shop.petstore.cucumber"},
             "gaps":[],"recipes":[],"testable":true}],"note":""}]}
            """;

    private static final String PLAN = """
            {"choices":[{"repository":"petstore","unit":".","recipe":"maven-junit-jupiter",
             "reason":"The unit has no unit tests to run."},
             {"repository":"petstore","unit":".","recipe":"maven-cucumber","spring":true,
             "reason":"The unit has no Cucumber, and it is a Spring Boot application."}]}
            """;

    private static final String SCENARIOS = """
            {"features":[{"repository":"petstore","unit":".","path":"src/test/resources/features/adopt-a-pet.feature",
             "name":"Adopt a pet","scenarios":[{"requirementId":"%s","criterion":1,
             "name":"An available pet is adopted",
             "steps":["Given a pet that is available","When a shopper adopts it","Then it is marked adopted"]}]}]}
            """;

    private static final String SCENARIO = "Adopt a pet > An available pet is adopted";

    private static final String TEST = "com.shop.petstore.adoption.AdoptionsTest";

    private static final String TEST_PATH = "src/test/java/com/shop/petstore/adoption/AdoptionsTest.java";

    private static final String STUB_TEST = """
            package com.shop.petstore.adoption;

            import org.junit.jupiter.api.Tag;
            import org.junit.jupiter.api.Test;

            import static org.junit.jupiter.api.Assertions.assertEquals;

            @Tag("%s")
            class AdoptionsTest {

                @Test
                void anAvailablePetIsMarkedAdopted() {
                    assertEquals("adopted", new Adoptions().adopt("Rex"));
                }
            }
            """;

    private static final String MEMBER_TEST = """
            package com.shop.petstore.adoption;

            import com.shop.petstore.pet.Pet;
            import org.junit.jupiter.api.Tag;
            import org.junit.jupiter.api.Test;

            import static org.junit.jupiter.api.Assertions.assertEquals;

            @Tag("%s")
            class AdoptionsTest {

                @Test
                void anAvailablePetIsMarkedAdopted() {
                    Pet pet = new Pet("Rex");
                    pet.adopt();
                    assertEquals("adopted", pet.getStatus());
                }
            }
            """;

    private static final String APPROVED = "{\"verdict\":\"approved\",\"findings\":[]}";

    private static final String EXPECTED_RED =
            "{\"allFailuresExpectedRed\":true,\"explanation\":\"The adoption tests reach the unimplemented adoption method.\"}";

    private String requirement = "";

    @Autowired
    private WorkflowSteps workflow;

    @Autowired
    private ScriptedCheckout checkout;

    @Autowired
    private MemoryStore memory;

    @Autowired
    private MemoryCodec codec;

    @Autowired
    private JsonMapper json;

    @Autowired
    @Qualifier("ollamaScript")
    private ScriptedChatModel judge;

    @Autowired
    @Qualifier("anthropicScript")
    private ScriptedChatModel design;

    @Before
    public void noCheckout() {
        this.checkout.reset();
    }

    @Given("a Maven checkout without JUnit or Cucumber, where this run wrote {string}")
    public void aMavenCheckoutWithoutTests(String requirement) {
        this.requirement = requirement;
        this.checkout.inspects(List.of(facts(BEFORE_SETUP), facts(AFTER_SETUP)))
                .wrote(List.of(new SpecRequirement(REPOSITORY, requirement, "Adopt a pet",
                        List.of("Given a pet that is available, when a shopper adopts it, then it is marked adopted"))))
                .runs(run(TestRun.BASELINE, TestRun.NO_TESTS, List.of(), ""))
                .runs(run(TestRun.SETUP, TestRun.NO_TESTS, List.of(), ""));
    }

    @Given("its new tests fail with {string}")
    public void itsNewTestsFailWith(String message) {
        this.checkout.runs(run(TestRun.RED, TestRun.FAILED, List.of(
                new TestRun.Outcome(TEST + " > anAvailablePetIsMarkedAdopted", "errored",
                        "java.lang.UnsupportedOperationException", message, ""),
                new TestRun.Outcome(SCENARIO, "errored", "java.lang.UnsupportedOperationException", message, "")), ""));
    }

    @Given("its build prints {string} before its tests run")
    public void itsBuildPrints(String output) {
        this.checkout.runs(run(TestRun.BASELINE, TestRun.NO_TESTS, List.of(), output));
    }

    @Given("the testing agents choose both recipes, cover {string} with a scenario and write a test for it, and the review approves them")
    public void theTestingAgentsCover(String requirement) {
        String tests = tests(requirement, STUB_TEST, List.of(stub(STUB, "adopt")), List.of());
        this.workflow.queueDesign(() -> {
            this.judge.respondsWith(PLAN);
            this.judge.respondsWith(EXPECTED_RED);
            this.design.respondsWith(SCENARIOS.formatted(requirement));
            this.design.respondsWith(tests);
            this.design.respondsWith(APPROVED);
        });
    }

    @Given("the review sends the stub {string} home to {string} once, then approves the tests that add {string} to it")
    public void theReviewSendsTheStubHome(String stub, String home, String method) {
        String first = tests(this.requirement, STUB_TEST, List.of(stub(stub, method)), List.of());
        String revise = this.json.writeValueAsString(Map.of("verdict", "revise", "findings", List.of(Map.of(
                "target", "stub", "ref", stub, "requirementId", this.requirement, "kind", "belongs-on-existing-type",
                "problem", "It only changes a pet's own status, which Pet holds.",
                "change", "Add the method to Pet, test it there, and drop the stub.", "home", home))));
        String second = tests(this.requirement, MEMBER_TEST, List.of(), List.of(Map.of("repository", REPOSITORY,
                "unit", ".", "type", home, "imports", List.of(), "methods", List.of(Map.of("name", method,
                        "returns", "void", "parameters", List.of(), "isStatic", false)))));
        this.workflow.queueDesign(() -> {
            this.judge.respondsWith(PLAN);
            this.judge.respondsWith(EXPECTED_RED);
            this.judge.respondsWith(EXPECTED_RED);
            this.design.respondsWith(SCENARIOS.formatted(this.requirement));
            this.design.respondsWith(first);
            this.design.respondsWith(revise);
            this.design.respondsWith(second);
            this.design.respondsWith(APPROVED);
        });
    }

    @Then("step {string} succeeded without choosing a recipe")
    public void stepSucceededWithoutARecipe(String step) {
        RunBoard board = board();
        assertThat(board.output(success(board, step), TestSetupPlan.class).choices()).isEmpty();
    }

    @Then("the recipes {string} were applied")
    public void theRecipesWereApplied(String recipes) {
        assertThat(this.checkout.setups()).singleElement()
                .satisfies(plan -> assertThat(plan.choices()).extracting(TestSetupPlan.Choice::recipe)
                        .containsExactly(recipes.split(", ")));
    }

    @Then("a scenario for each criterion of {string} was written, then its test and a stub")
    public void aScenarioWasWrittenThenItsTest(String requirement) {
        assertThat(this.checkout.scenarios()).singleElement()
                .satisfies(draft -> assertThat(draft.scenarios()).extracting(placed -> placed.scenario().requirementId())
                        .containsExactly(requirement));
        assertThat(this.checkout.tests()).singleElement().satisfies(tests -> {
            assertThat(tests.files()).flatExtracting(RedTests.TestFile::tagged).containsExactly(requirement);
            assertThat(tests.stubs()).extracting(RedTests.Stub::type).containsExactly(STUB);
        });
    }

    @Then("the checkout's tests ran for {string}")
    public void theCheckoutsTestsRanFor(String kinds) {
        assertThat(this.checkout.ran()).containsExactly(kinds.split(", "));
        assertThat(TestRun.recorded(board().view())).extracting(TestRun::kind).containsExactly(kinds.split(", "));
    }

    @Then("the unit step's success carries the RED run, whose tests fail with {string}")
    public void theUnitStepCarriesTheRedRun(String message) {
        RunBoard board = board();
        TestRun run = board.output(success(board, AgentId.TESTS_UNIT.value()), RedTests.class).run();
        assertThat(run).isNotNull();
        assertThat(run.kind()).isEqualTo(TestRun.RED);
        assertThat(run.status()).isEqualTo(TestRun.FAILED);
        assertThat(run.outcomes()).extracting(TestRun.Outcome::message).containsOnly(message);
        assertThat(board.output(success(board, AgentId.TESTS_SCENARIOS.value()), ScenarioDraft.class).scenarios())
                .extracting(placed -> placed.scenario().name()).containsExactly("An available pet is adopted");
    }

    @Then("the technical design gained no architecture review")
    public void theTechnicalDesignGainedNoReview() {
        assertThat(this.checkout.reviews()).isEmpty();
    }

    @Then("the factory took back {string} before the second round added {string} to {string}")
    public void theFactoryTookBack(String step, String method, String type) {
        assertThat(this.checkout.takenBack()).containsExactly(new StepKey(step));
        assertThat(this.checkout.tests()).hasSize(2).last().satisfies(tests -> {
            assertThat(tests.stubs()).isEmpty();
            assertThat(tests.members()).singleElement().satisfies(members -> {
                assertThat(members.type()).isEqualTo(type);
                assertThat(members.methods()).extracting(RedTests.Method::name).containsExactly(method);
            });
        });
    }

    @Then("the technical design ends with what the review of round {int} found about {string}")
    public void theTechnicalDesignEndsWith(int round, String ref) {
        assertThat(this.checkout.reviews()).singleElement().satisfies(resolved -> assertThat(resolved)
                .singleElement().asString().startsWith("Test round " + round + ": belongs-on-existing-type in the stub "
                        + ref));
    }

    private ProjectFacts facts(String text) {
        return this.json.readValue(text, ProjectFacts.class);
    }

    /** The unit step's reply: one test of {@code requirement} with {@code content}, and its stubs and methods. */
    private String tests(String requirement, String content, List<Map<String, Object>> stubs,
            List<Map<String, Object>> members) {
        return this.json.writeValueAsString(Map.of(
                "files", List.of(Map.of("repository", REPOSITORY, "unit", ".", "path", TEST_PATH,
                        "content", content.formatted(requirement), "requirementIds", List.of(requirement))),
                "stubs", stubs, "members", members));
    }

    private static Map<String, Object> stub(String type, String method) {
        return Map.of("repository", REPOSITORY, "unit", ".", "type", type, "kind", "class", "imports", List.of(),
                "constructors", List.of(), "methods", List.of(Map.of("name", method, "returns", "String",
                        "parameters", List.of(Map.of("type", "String", "name", "pet")), "isStatic", false)));
    }

    private static TestRun run(String kind, String status, List<TestRun.Outcome> outcomes, String output) {
        int failed = (int) outcomes.stream().filter(TestRun.Outcome::failed).count();
        return new TestRun(REPOSITORY, ".", kind, status, true, failed == 0 ? 0 : 1, outcomes.size(), 0, failed, 0,
                outcomes, output);
    }

    private RunBoard board() {
        return new RunBoard(this.memory, this.codec, this.workflow.work());
    }

    private static RecordedAttempt success(RunBoard board, String step) {
        return board.attempts().stream()
                .filter(recorded -> recorded.attempt().agent().equals(step)
                        && recorded.attempt().result() == StepAttempt.Result.SUCCEEDED)
                .reduce((earlier, later) -> later)
                .orElseThrow(() -> new AssertionError("step " + step + " has no successful attempt"));
    }
}
