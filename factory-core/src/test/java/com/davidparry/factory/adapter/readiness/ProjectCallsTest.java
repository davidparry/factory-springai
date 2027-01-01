package com.davidparry.factory.adapter.readiness;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.spec.McpSchema.CallToolRequest;
import io.modelcontextprotocol.spec.McpSchema.CallToolResult;
import io.modelcontextprotocol.spec.McpSchema.TextContent;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.testing.ProjectFacts;
import com.davidparry.factory.domain.testing.RedTests;
import com.davidparry.factory.domain.testing.ScenarioDraft;
import com.davidparry.factory.domain.testing.TestRun;
import com.davidparry.factory.domain.testing.TestSetupPlan;
import com.davidparry.factory.testsupport.RecordingAgentObserver;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ProjectCallsTest {

    private static final AgentId STEP = AgentId.TESTS_SETUP;

    private static final String URL = "https://github.com/acme/shop";

    private final McpSyncClient client = mock(McpSyncClient.class);

    private final RecordingAgentObserver observer = new RecordingAgentObserver();

    @Test
    void anInspectionIsEachUnitWithItsBuildCodeFrameworksLayoutGapsAndRecipes() {
        answers("""
                {"root":"/work/shop","fingerprint":"f1","git":{"branch":"main"},"units":[{"id":".",
                "ecosystem":"maven","languages":["java"],"languageVersion":"25","build":{"file":"pom.xml","root":".",
                "launcher":"./mvnw","runnable":true,"missing":[]},"basePackage":"com.shop",
                "entryPoints":["com.shop.ShopApplication"],"types":{"production":["com.shop.Cart"],
                "productionFiles":["src/main/java/com/shop/Cart.java"],"tests":["com.shop.CartTest"],"testFiles":[]},
                "frameworks":{"unit":[{"id":"junit-jupiter","wired":true,"evidence":["spring-boot-starter-test"]}],
                "bdd":[],"platform":[{"id":"spring-boot","wired":false,"evidence":[]}]},"layout":{
                "production":["src/main/java"],"tests":["src/test/java"],"testResources":["src/test/resources"],
                "features":"src/test/resources/features","glue":""},"gaps":["bdd-missing"],
                "recipes":["maven-cucumber"],"testable":true},{"id":"web"}],"nextStep":"Call test_setup_apply."}""");

        ProjectFacts.Checkout checkout = ProjectCalls.inspect(this.client, "shop", URL, STEP, this.observer);

        assertThat(checkout).isEqualTo(new ProjectFacts.Checkout("shop", URL, "f1", List.of(new ProjectFacts.Unit(".",
                "maven", List.of("java"), new ProjectFacts.Build("pom.xml", "./mvnw", true, List.of()), "com.shop",
                List.of("com.shop.Cart"), List.of("com.shop.CartTest"), List.of(
                        new ProjectFacts.Framework("junit-jupiter", "unit", true, List.of("spring-boot-starter-test")),
                        new ProjectFacts.Framework("spring-boot", "platform", false, List.of())),
                new ProjectFacts.Layout(List.of("src/main/java"), List.of("src/test/java"),
                        List.of("src/test/resources"), "src/test/resources/features", ""),
                List.of("bdd-missing"), List.of("maven-cucumber"), true), new ProjectFacts.Unit("web", "", List.of(),
                        null, "", List.of(), List.of(), List.of(), null, List.of(), List.of(), false)), ""));
        assertThat(requests()).extracting(CallToolRequest::name, CallToolRequest::arguments)
                .containsExactly(tuple("project_inspect", Map.of()));
        assertThat(this.observer.mcpCalls()).containsExactly("tests.setup/project_inspect/traced");
    }

    @Test
    void aRecipeTakesOnlyTheOptionsTheChoiceGivesAndReportsWhatItAddedAndWrote() {
        answers("{\"added\":[\"io.cucumber:cucumber-java (test)\"],\"changed\":[\"pom.xml\"],\"kept\":[]}", "{}");

        ProjectCalls.Applied done = ProjectCalls.apply(this.client,
                new TestSetupPlan.Choice("shop", ".", "maven-cucumber", true, "com.shop.steps", "no Cucumber"), STEP,
                this.observer);
        ProjectCalls.Applied nothing = ProjectCalls.apply(this.client,
                new TestSetupPlan.Choice("", "web", "maven-junit-jupiter", null, null, "no JUnit"), STEP, this.observer);

        assertThat(done).isEqualTo(new ProjectCalls.Applied(List.of("io.cucumber:cucumber-java (test)"),
                List.of("pom.xml")));
        assertThat(nothing).isEqualTo(new ProjectCalls.Applied(List.of(), List.of()));
        assertThat(requests()).extracting(CallToolRequest::name, CallToolRequest::arguments).containsExactly(
                tuple("test_setup_apply", Map.of("unit", ".", "recipe", "maven-cucumber", "options",
                        Map.of("spring", true, "glue", "com.shop.steps"))),
                tuple("test_setup_apply", Map.of("unit", "web", "recipe", "maven-junit-jupiter")));
        assertThat(new ProjectCalls.Applied(List.of(), List.of()).added()).isEmpty();
        assertThat(ProjectCalls.apply(this.client, new TestSetupPlan.Choice("", ".", "maven-cucumber", false, null, ""),
                STEP, this.observer)).isEqualTo(new ProjectCalls.Applied(List.of(), List.of()));
        assertThat(requests().getLast().arguments()).isEqualTo(Map.of("unit", ".", "recipe", "maven-cucumber",
                "options", Map.of("spring", false)));
    }

    @Test
    void aFeatureFileAScenarioATestSourceAndAStubAreWrittenAsTheServerTakesThem() {
        answers("{\"path\":\"src/test/resources/features/cart.feature\"}", "{\"scenario\":\"Add an item\"}",
                "{\"path\":\"src/test/java/com/shop/CartTest.java\"}",
                "{\"path\":\"src/main/java/com/shop/PriceCalculator.java\"}", "{}");
        String feature = "src/test/resources/features/cart.feature";

        ProjectCalls.feature(this.client, feature, "Cart", AgentId.TESTS_SCENARIOS, this.observer);
        ProjectCalls.scenario(this.client, feature, new ScenarioDraft.Scenario("REQ-001", 1, "Add an item",
                List.of("Given an empty cart", "When I add a book", "Then the cart holds 1 item")),
                AgentId.TESTS_SCENARIOS, this.observer);
        ProjectCalls.source(this.client, ".", "src/test/java/com/shop/CartTest.java", "class CartTest {}",
                AgentId.TESTS_UNIT, this.observer);
        String stub = ProjectCalls.stub(this.client, ".", new RedTests.Stub("shop", ".", "com.shop.PriceCalculator",
                "class", List.of("java.util.List"), List.of(new RedTests.Constructor(List.of(
                        new RedTests.Parameter("Rates", "rates")))),
                List.of(new RedTests.Method("total", "long", List.of(new RedTests.Parameter("List<Item>", "items")),
                        false), new RedTests.Method("of", null, List.of(), true))), AgentId.TESTS_UNIT, this.observer);
        String unnamed = ProjectCalls.stub(this.client, ".", new RedTests.Stub("", ".", "com.shop.Rates", "interface",
                null, null, null), AgentId.TESTS_UNIT, this.observer);

        assertThat(stub).isEqualTo("src/main/java/com/shop/PriceCalculator.java");
        assertThat(unnamed).as("a reply that names no path").isEmpty();
        assertThat(requests()).extracting(CallToolRequest::name, CallToolRequest::arguments).containsExactly(
                tuple("feature_create", Map.of("path", feature, "name", "Cart")),
                tuple("scenario_add", Map.of("feature", feature, "req", "REQ-001", "name", "Add an item", "steps",
                        List.of("Given an empty cart", "When I add a book", "Then the cart holds 1 item"))),
                tuple("test_source_write", Map.of("unit", ".", "path", "src/test/java/com/shop/CartTest.java",
                        "content", "class CartTest {}")),
                tuple("stub_write", Map.of("unit", ".", "type", "com.shop.PriceCalculator", "kind", "class",
                        "imports", List.of("java.util.List"), "constructors", List.of(Map.of("parameters",
                                List.of(Map.of("type", "Rates", "name", "rates")))),
                        "methods", List.of(Map.of("name", "total", "returns", "long", "parameters",
                                List.of(Map.of("type", "List<Item>", "name", "items")), "static", false),
                                Map.of("name", "of", "returns", "void", "parameters", List.of(), "static", true)))),
                tuple("stub_write", Map.of("unit", ".", "type", "com.shop.Rates", "kind", "interface", "imports",
                        List.of(), "constructors", List.of(), "methods", List.of())));
    }

    @Test
    void theUndefinedStepsAreEachMissingStepAndEachUnreadableDefinition() {
        answers("""
                {"unit":".","definitions":3,"steps":4,"missing":[{"feature":"src/test/resources/features/cart.feature",
                "scenario":"Add an item","step":"I add a book"}],"unreadable":["step definition \\"{bad\\": no"]}""",
                "{\"missing\":[],\"unreadable\":[]}");

        List<String> undefined = ProjectCalls.undefined(this.client, ".",
                List.of("src/test/resources/features/cart.feature"), AgentId.TESTS_UNIT, this.observer);

        assertThat(undefined).containsExactly(
                "src/test/resources/features/cart.feature, scenario \"Add an item\": no step definition matches "
                        + "\"I add a book\"",
                "unreadable: step definition \"{bad\": no");
        assertThat(ProjectCalls.undefined(this.client, ".", List.of(), AgentId.TESTS_UNIT, this.observer)).isEmpty();
        assertThat(requests()).extracting(CallToolRequest::name, CallToolRequest::arguments).containsExactly(
                tuple("step_definitions_find", Map.of("unit", ".", "features",
                        List.of("src/test/resources/features/cart.feature"))),
                tuple("step_definitions_find", Map.of("unit", ".", "features", List.of())));
    }

    @Test
    void aRunIsItsStatusCountsAndOutcomesAndARunThisHostCannotMakeIsUnverified() {
        answers("""
                {"unit":".","status":"failed","runner":"./mvnw","command":"./mvnw -B test","compiled":true,
                "exitCode":1,"tests":3,"failures":1,"errors":1,"skipped":0,"outcomes":[{"test":"com.shop.CartTest > adds",
                "outcome":"failed","type":"org.opentest4j.AssertionFailedError","message":"expected 1"},
                {"test":"com.shop.CartTest > totals","outcome":"errored","type":"java.lang.IllegalStateException",
                "message":"Failed to load ApplicationContext",
                "cause":"java.lang.UnsupportedOperationException: not implemented: Cart"},
                {"test":"com.shop.ShopTest > loads","outcome":"passed"}],
                "phase":"red","nextStep":"Tests failed."}""",
                "{\"unit\":\".\",\"status\":\"timeout\",\"compiled\":true,\"exitCode\":null,\"tests\":0,\"output\":\"...\"}",
                "{\"unit\":\".\",\"status\":\"unavailable\",\"missing\":[\"javac is not on the PATH\"]}");

        TestRun failed = ProjectCalls.run(this.client, "shop", ".", TestRun.RED, AgentId.TESTS_UNIT, this.observer);
        TestRun stopped = ProjectCalls.run(this.client, "shop", ".", TestRun.BASELINE, STEP, this.observer);
        TestRun unverified = ProjectCalls.run(this.client, "shop", ".", TestRun.SETUP, STEP, this.observer);

        assertThat(failed).isEqualTo(new TestRun("shop", ".", TestRun.RED, TestRun.FAILED, true, 1, 3, 1, 1, 0, List.of(
                new TestRun.Outcome("com.shop.CartTest > adds", "failed", "org.opentest4j.AssertionFailedError",
                        "expected 1", ""),
                new TestRun.Outcome("com.shop.CartTest > totals", "errored", "java.lang.IllegalStateException",
                        "Failed to load ApplicationContext", "java.lang.UnsupportedOperationException: not implemented: Cart"),
                new TestRun.Outcome("com.shop.ShopTest > loads", "passed", "", "", "")), ""));
        assertThat(stopped).isEqualTo(new TestRun("shop", ".", TestRun.BASELINE, TestRun.TIMEOUT, true, null, 0, 0, 0,
                0, List.of(), "..."));
        assertThat(unverified).isEqualTo(TestRun.unverified("shop", ".", TestRun.SETUP,
                List.of("javac is not on the PATH")));
        assertThat(requests()).extracting(CallToolRequest::arguments).containsOnly(Map.of("unit", "."));
        assertThat(this.observer.mcpCalls()).containsExactly("tests.unit/run_tests/traced",
                "tests.setup/run_tests/traced", "tests.setup/run_tests/traced");
    }

    @Test
    void aRefusedCallIsRefusedInTheServersWords() {
        when(this.client.callTool(any(CallToolRequest.class))).thenReturn(
                new CallToolResult(List.of(new TextContent("Unit web is not one the factory runs tests for.")), true,
                        null, Map.of()));

        assertThatThrownBy(() -> ProjectCalls.run(this.client, "shop", "web", TestRun.RED, AgentId.TESTS_UNIT,
                this.observer)).isInstanceOf(SpecCalls.Refused.class)
                .hasMessage("Unit web is not one the factory runs tests for.");
    }

    @Test
    void aSecurityScanPrefixesEachFindingWithTheRepository() {
        answers("""
                {"summary":"Scanned 1 files. Found 1 findings (0 critical, 1 high, 0 medium, 0 info).",
                "findings":[{"area":"secrets","severity":"high","title":"Credential assignment in source",
                "evidence":"application.yml: password=[redacted]","remediation":"Move the credential."}]}
                """);

        var evidence = ProjectCalls.security(this.client, "shop", AgentId.SECURITY_REVIEW, this.observer);

        assertThat(evidence.summary()).contains("Scanned 1 files");
        assertThat(evidence.findings()).singleElement().satisfies(finding -> {
            assertThat(finding.evidence()).isEqualTo("shop: application.yml: password=[redacted]");
            assertThat(finding.area()).isEqualTo("secrets");
        });
        assertThat(requests()).extracting(CallToolRequest::name, CallToolRequest::arguments)
                .containsExactly(tuple("security_inspect", Map.of()));

        answers("{\"summary\":\"Scanned 0 files. Found 0 findings (0 critical, 0 high, 0 medium, 0 info).\"}");
        assertThat(ProjectCalls.security(this.client, "shop", AgentId.SECURITY_REVIEW, this.observer).findings())
                .isEmpty();
    }

    @Test
    void markingDeliveryRequiresTheNamedRequirementItsImplementedStatusAndAWrite() {
        answers(
                "{\"id\":\"REQ-WRONG\",\"status\":\"implemented\",\"written\":true}",
                "{\"id\":\"REQ-1\",\"status\":\"approved\",\"written\":true}",
                "{\"id\":\"REQ-1\",\"status\":\"implemented\",\"written\":false}",
                "{\"id\":\"REQ-1\",\"status\":\"implemented\",\"written\":true}");

        for (int attempt = 0; attempt < 3; attempt++) {
            assertThatThrownBy(() -> ProjectCalls.markImplemented(this.client, "REQ-1", STEP, this.observer))
                    .isInstanceOf(SpecCalls.Refused.class);
        }
        ProjectCalls.markImplemented(this.client, "REQ-1", STEP, this.observer);
        assertThat(requests()).hasSize(4).extracting(CallToolRequest::name)
                .containsOnly("requirement_mark_implemented");
    }

    private void answers(String... replies) {
        CallToolResult[] results = Arrays.stream(replies)
                .map(reply -> new CallToolResult(List.of(new TextContent(reply)), false, null, Map.of()))
                .toArray(CallToolResult[]::new);
        when(this.client.callTool(any(CallToolRequest.class))).thenReturn(results[0],
                Arrays.copyOfRange(results, 1, results.length));
    }

    private List<CallToolRequest> requests() {
        ArgumentCaptor<CallToolRequest> calls = ArgumentCaptor.forClass(CallToolRequest.class);
        verify(this.client, atLeastOnce()).callTool(calls.capture());
        return calls.getAllValues();
    }
}
