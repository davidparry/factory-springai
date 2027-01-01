package com.davidparry.factory.specmcp;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The spec harness's MCP conformance cases for the tools this server presents, spoken to over MCP as the
 * factory's client speaks to it. Every project starts as the harness's did: the string calculator kata,
 * one pending requirement and its feature file. The cases that need tools this server does not have
 * (requirement_ask, command_run, start_refactor) are left out: an ask's breakdown is written with
 * requirement_create instead. The kata has no build, so run_tests has no unit to run, and a GREEN run is
 * written into {@code .spec/state.json} by hand.
 */
@Timeout(60)
class McpConformanceTest {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private static final String SPEC_PATH = "requirements/requirements.json";

    private static final String SPEC = """
            {
              "project": "String Calculator Kata",
              "requirements": [
                {
                  "id": "REQ-001",
                  "title": "Empty string returns zero",
                  "status": "pending",
                  "story": "As a user, I want an empty string to return 0 so that sums start clean.",
                  "acceptanceCriteria": [
                    "Given an empty string \\"\\", when add is called, then the result is 0"
                  ],
                  "featureFile": "features/calc.feature"
                }
              ]
            }""";

    private static final String FEATURE = "@REQ-001\nFeature: String calculator\n\n  @REQ-001\n"
            + "  Scenario: Empty string returns zero\n    Given a calculator\n    When add is called with \"\"\n"
            + "    Then the result is 0\n";

    private static final String ENUMERATED = "1. sum numbers from a comma separated string; 2. an empty string "
            + "sums to zero";

    private static final String SUM_STORY = "As a user, I want comma sums so that totals come from one input.";

    private static final String SUM_CRITERION = "Given the input \"1,2\", when add is called, then the result is 3";

    private static final String EMPTY_STORY = "As a user, I want empty input to be 0 so that no input is a safe "
            + "default.";

    private static final String EMPTY_CRITERION = "Given an empty string \"\", when add is called, then the result "
            + "is 0";

    @TempDir
    Path dir;

    private Path root;

    private PipedSpecServer server;

    @BeforeEach
    void writeTheKata() throws IOException {
        this.root = this.dir.toRealPath();
        write(SPEC_PATH, SPEC);
        write("features/calc.feature", FEATURE);
    }

    @AfterEach
    void stopTheServer() throws IOException {
        if (this.server != null) {
            this.server.close();
        }
    }

    @Test
    void listRequirementsGivesTheFieldsTheFactoryReadsInTheirWireOrder() {
        assertThat(server().call("list_requirements", Map.of())).isEqualTo(new PipedSpecServer.Reply("""
                {
                  "project": "String Calculator Kata",
                  "requirements": [
                    {
                      "id": "REQ-001",
                      "title": "Empty string returns zero",
                      "status": "pending",
                      "file": "requirements/requirements.json"
                    }
                  ]
                }""", false));
    }

    @Test
    void aSpecSplitAcrossIncludedFilesServesTheMergedView() {
        write(SPEC_PATH, SPEC.replace("\"project\": \"String Calculator Kata\",",
                "\"project\": \"String Calculator Kata\",\n  \"includes\": [\"core/math.json\"],"));
        write("requirements/core/math.json", """
                {
                  "requirements": [
                    {
                      "id": "REQ-002",
                      "title": "Two numbers are summed",
                      "status": "pending",
                      "story": "As a user, I want comma sums so that totals come from one input.",
                      "acceptanceCriteria": [
                        "Given \\"1,2\\", when add is called, then the result is 3"
                      ]
                    }
                  ]
                }""");

        Map<String, Object> body = ok("list_requirements", Map.of());
        assertThat(body).containsEntry("project", "String Calculator Kata");
        assertThat(rows(body.get("requirements"))).extracting(row -> row.get("id") + " " + row.get("file"))
            .containsExactly("REQ-001 requirements/requirements.json", "REQ-002 requirements/core/math.json");
        assertThat((String) ok("get_requirement", Map.of("id", "REQ-002")).get("workflowHint")).contains("@REQ-002");
        assertThat(ok("validate_spec", Map.of())).containsEntry("valid", true);
    }

    @Test
    void getRequirementIsEnrichedAndAnUnknownIdNamesTheRecoveryTool() {
        Map<String, Object> body = ok("get_requirement", Map.of("id", "REQ-001"));
        assertThat(body).containsEntry("id", "REQ-001").containsEntry("featureLocation", "features/calc.feature");
        assertThat((String) body.get("workflowHint")).contains("@REQ-001");
        assertThat((String) body.get("stepDefinitions")).endsWith("StringCalculatorSteps.java");

        assertThat(refused("get_requirement", Map.of("id", "REQ-999")))
            .isEqualTo("No requirement with id 'REQ-999'. Call list_requirements to see valid ids.");
    }

    @Test
    void validateSpecReportsValidWithTheForwardLookingNextStep() {
        Map<String, Object> body = ok("validate_spec", Map.of());
        assertThat(body).containsEntry("valid", true).containsEntry("issues", List.of());
        assertThat((String) body.get("nextStep")).startsWith("The spec is valid.");
    }

    @Test
    void refineRequirementJudgesTheWordingOnDiskAfterEveryReword() {
        assertThat(ok("refine_requirement", Map.of("id", "REQ-001"))).containsEntry("id", "REQ-001")
            .containsEntry("clean", true).containsEntry("findings", List.of());

        ok("requirement_reword", Map.of("id", "REQ-001", "story", "the calculator should handle newlines quickly"));
        Map<String, Object> vague = ok("refine_requirement", Map.of("id", "REQ-001"));
        assertThat(vague).containsEntry("clean", false);
        assertThat(texts(vague.get("findings"))).anyMatch(finding -> finding.contains("missing the actor"));
        assertThat((String) vague.get("nextStep")).contains("Call requirement_reword to address each finding");

        ok("requirement_reword",
                Map.of("id", "REQ-001", "story", "As a user, I want newline sums so that multi-line input works."));
        Map<String, Object> clean = ok("refine_requirement", Map.of("id", "REQ-001"));
        assertThat(clean).containsEntry("clean", true);
        assertThat((String) clean.get("nextStep")).contains("write the Gherkin scenario");

        assertThat(refused("refine_requirement", Map.of("id", "REQ-999"))).startsWith("No requirement with id 'REQ-999'");
    }

    @Test
    void theFeatureToolsListAndReadTheProjectsFeatureFiles() {
        assertThat(rows(reply("feature_list", Map.of()))).first()
            .satisfies(feature -> assertThat(feature).containsEntry("path", "features/calc.feature"));
        assertThat(ok("feature_read", Map.of("path", "features/calc.feature"))).containsEntry("name", "String calculator");
        assertThat(refused("feature_read", Map.of("path", "features/nope.feature"))).contains("no such feature file");
    }

    @Test
    void theScenarioWritersEditTheKatasFeatureFileAndTheRunnerNeedsABuild() {
        ok("scenario_add", Map.of("feature", "features/calc.feature", "req", "REQ-001", "name",
                "One number returns itself", "steps", List.of("Given a calculator", "When add is called with \"7\"",
                        "Then the result is 7")));
        ok("scenario_update", Map.of("feature", "features/calc.feature", "name", "One number returns itself", "steps",
                List.of("Given a calculator", "When add is called with \"8\"", "Then the result is 8")));
        assertThat(read("features/calc.feature")).isEqualTo(FEATURE + "\n  @REQ-001\n"
                + "  Scenario: One number returns itself\n    Given a calculator\n    When add is called with \"8\"\n"
                + "    Then the result is 8\n");

        assertThat(refused("scenario_add", Map.of("feature", "features/calc.feature", "req", "REQ-001", "name",
                "Empty string returns zero", "steps", List.of("Given a calculator")))).contains("already exists");
        assertThat(ok("scenario_delete", Map.of("feature", "features/calc.feature", "name",
                "One number returns itself"))).containsEntry("scenarios", 1);
        assertThat(read("features/calc.feature")).isEqualTo(FEATURE);
        assertThat(refused("run_tests", Map.of())).contains("No unit here is one the factory runs tests for");
    }

    @Test
    void requirementRewordWritesCriteriaWhoseEscapingSurvivesTheRoundTrip() {
        String criterion = "Given \"//+\\n1+2\", when add is called, then the result is 3";
        Map<String, Object> body = ok("requirement_reword", Map.of("id", "REQ-001", "title",
                "Custom delimiters can be declared on the first line", "acceptance_criteria", List.of(criterion)));
        assertThat(body).containsEntry("id", "REQ-001").containsEntry("written", true);
        assertThat((String) body.get("nextStep")).contains("requirement_reword").doesNotContain("spec ");

        assertThat(ok("validate_spec", Map.of())).containsEntry("valid", true);
        assertThat(ok("get_requirement", Map.of("id", "REQ-001")))
            .containsEntry("acceptanceCriteria", List.of(criterion))
            .containsEntry("title", "Custom delimiters can be declared on the first line")
            .containsEntry("featureLocation", "features/calc.feature");

        String onDisk = read(SPEC_PATH);
        assertThat(onDisk).contains("\"Given \\\"//+\\\\n1+2\\\", when add is called, then the result is 3\"")
            .endsWith("}\n")
            .doesNotEndWith("}\n\n");
    }

    @Test
    void requirementRewordRefusesAnUnknownIdAndACriterionThatIsNotGivenWhenThen() {
        assertThat(refused("requirement_reword", Map.of("id", "REQ-999"))).startsWith("No requirement with id 'REQ-999'");
        assertThat(refused("requirement_reword",
                Map.of("id", "REQ-001", "acceptance_criteria", List.of("the result should be 6"))))
            .contains("must be phrased Given/When/Then");
        assertThat(read(SPEC_PATH)).doesNotContain("the result should be 6");
    }

    @Test
    void anAskPreservesTheRequestDerivesWhatIsCreatedUnderItAndIsSettledByDecisions() {
        Map<String, Object> asked = ok("requirement_create", Map.of("request", ENUMERATED));
        assertThat(asked).containsEntry("id", "ASK-001").containsEntry("written", true);
        assertThat((String) asked.get("nextStep")).doesNotContain("spec ");

        assertThat(ok("requirement_create", child("Sum numbers from a comma separated string", SUM_STORY,
                SUM_CRITERION, "user"))).containsEntry("id", "REQ-002").containsEntry("written", true);
        assertThat(ok("requirement_create",
                child("An empty string sums to zero", EMPTY_STORY, EMPTY_CRITERION, "user")))
            .containsEntry("id", "REQ-003");

        Map<String, Object> settled = ok("requirement_decide",
                Map.of("id", "ASK-001", "complete", true, "confirmed", true, "by", "user"));
        assertThat(settled).containsEntry("ask", "ASK-001").containsEntry("request", ENUMERATED)
            .containsEntry("derived", List.of("REQ-002", "REQ-003")).containsEntry("pending", List.of())
            .containsEntry("ready", true);

        Map<String, Object> reopened = ok("requirement_decide",
                Map.of("id", "ASK-001", "complete", false, "confirmed", false, "by", "user"));
        assertThat(reopened).containsEntry("ready", false).containsEntry("derived", List.of("REQ-002", "REQ-003"));

        assertThat(ok("validate_spec", Map.of())).containsEntry("valid", true);
    }

    @Test
    void aChildTheReviewBlocksIsLinkedButNotAcceptedAutomatically() {
        ok("requirement_create", Map.of("request", ENUMERATED));

        Map<String, Object> blocked = ok("requirement_create",
                child("Empty string returns zero", EMPTY_STORY, EMPTY_CRITERION, "automatic"));
        assertThat(blocked).containsEntry("id", "REQ-002").containsEntry("written", true);
        assertThat((String) blocked.get("nextStep")).contains("linked to ASK-001 but not accepted", "duplicates REQ-001",
                "requirement_decide");

        assertThat(ok("get_requirement", Map.of("id", "REQ-002"))).containsEntry("parent", "ASK-001")
            .doesNotContainKey("acceptedBy");
        assertThat(ok("requirement_decide", Map.of("id", "ASK-001"))).containsEntry("ready", false);
    }

    @Test
    void requirementDecideRecordsRejectionsExclusionsAndAnswersByNumber() {
        ok("requirement_create", Map.of("request", ENUMERATED));
        ok("requirement_create", child("Sum numbers from a comma separated string", SUM_STORY, SUM_CRITERION, "user"));
        ok("requirement_create", child("An empty string sums to zero", EMPTY_STORY, EMPTY_CRITERION, "user"));

        Map<String, Object> decided = ok("requirement_decide", Map.of("id", "ASK-001",
                "reject", List.of(Map.of("number", 1, "reason", "already covered by REQ-001")),
                "exclude", List.of(Map.of("number", 2, "reason", "out of scope for the first release")),
                "by", "user"));
        assertThat(decided).containsEntry("rejected", List.of(1)).containsEntry("excluded", List.of(2))
            .containsEntry("pending", List.of());
        assertThat(read(SPEC_PATH)).contains("already covered by REQ-001", "out of scope for the first release");

        write(SPEC_PATH, read(SPEC_PATH).replaceFirst("\"type\": \"ask_requirement\",",
                "\"type\": \"ask_requirement\",\n      \"questions\": [{\"number\": 1, "
                        + "\"text\": \"Should a sum be rounded?\", \"blocking\": true}],"));
        assertThat(rows(ok("requirement_decide", Map.of("id", "ASK-001")).get("openQuestions")))
            .singleElement().satisfies(question -> assertThat(question).containsEntry("blocking", true));
        Map<String, Object> answered = ok("requirement_decide", Map.of("id", "ASK-001",
                "answers", List.of(Map.of("number", 1, "answer", "round results to two decimals")), "by", "user"));
        assertThat(answered).containsEntry("openQuestions", List.of());

        assertThat(ok("requirement_decide", Map.of("id", "ASK-001"))).containsEntry("ask", "ASK-001");
    }

    @Test
    void requirementCreateWritesAnAskOrAPlainRequirementAndRefusesBothAtOnce() {
        assertThat(ok("requirement_create", Map.of("request", "1. sum numbers; 2. empty input is zero")))
            .containsEntry("id", "ASK-001").containsEntry("written", true);
        assertThat(ok("requirement_create", Map.of("title", "An empty string sums to zero", "story", EMPTY_STORY,
                "acceptance_criteria", List.of(EMPTY_CRITERION))))
            .containsEntry("id", "REQ-002").containsEntry("written", true);

        assertThat(refused("requirement_create", Map.of("request", "sum some numbers", "parent", "ASK-001")))
            .contains("does not have a parent of its own");
        assertThat(refused("requirement_create",
                Map.of("request", "1. sum numbers", "acceptance_criteria", List.of(SUM_CRITERION))))
            .isNotBlank();

        assertThat(ok("validate_spec", Map.of())).containsEntry("valid", true);
    }

    @Test
    void requirementUpdateRewordsReopensAnAskAndUnlinksAChild() {
        ok("requirement_create", Map.of("request", ENUMERATED));
        ok("requirement_create", child("Sum numbers from a comma separated string", SUM_STORY, SUM_CRITERION, "user"));

        assertThat(ok("requirement_update", Map.of("id", "REQ-002", "title", "Comma separated numbers are summed",
                "story", SUM_STORY, "by", "user")))
            .containsEntry("id", "REQ-002").containsEntry("written", true);
        assertThat(ok("get_requirement", Map.of("id", "REQ-002")))
            .containsEntry("title", "Comma separated numbers are summed");

        assertThat(ok("requirement_update",
                Map.of("id", "ASK-001", "request", "1. sum numbers; 2. empty input is zero; 3. refuse negatives")))
            .containsEntry("id", "ASK-001").containsEntry("written", true);

        assertThat(ok("requirement_update", Map.of("id", "REQ-002", "unlink", true))).containsEntry("id", "REQ-002");
        assertThat(ok("get_requirement", Map.of("id", "REQ-002"))).doesNotContainKey("parent");

        assertThat(refused("requirement_update", Map.of("id", "REQ-002", "request", "something else")))
            .contains("keeps no request");
        assertThat(refused("requirement_update", Map.of("id", "REQ-999"))).contains("REQ-999");
    }

    @Test
    void requirementDeleteRemovesOneAndNeedsCascadeForAnAsk() {
        ok("requirement_create", Map.of("request", ENUMERATED));
        ok("requirement_create", child("Sum numbers from a comma separated string", SUM_STORY, SUM_CRITERION, "user"));
        ok("requirement_create", child("An empty string sums to zero", EMPTY_STORY, EMPTY_CRITERION, "user"));

        assertThat(ok("requirement_delete", Map.of("id", "REQ-003"))).containsEntry("removed", List.of("REQ-003"))
            .containsEntry("parent", "ASK-001").containsEntry("written", true);
        assertThat(refused("requirement_delete", Map.of("id", "ASK-001"))).contains("cascade");
        assertThat(texts(ok("requirement_delete", Map.of("id", "ASK-001", "cascade", true)).get("removed")))
            .contains("ASK-001", "REQ-002");

        assertThat(rows(ok("list_requirements", Map.of()).get("requirements"))).extracting(row -> row.get("id"))
            .containsExactly("REQ-001");
    }

    @Test
    void theAskToolsRefuseABySayingNeitherPartyAndWriteNothing() {
        ok("requirement_create", Map.of("request", ENUMERATED));
        String before = read(SPEC_PATH);

        assertThat(List.of(
                refused("requirement_create",
                        child("Sum numbers from a comma separated string", SUM_STORY, SUM_CRITERION, "nonsense")),
                refused("requirement_update", Map.of("id", "REQ-001", "title", "Reworded", "by", "nonsense")),
                refused("requirement_decide", Map.of("id", "ASK-001", "accept", List.of(1), "by", "nonsense"))))
            .allSatisfy(text -> assertThat(text).contains("by must be \"user\" or \"automatic\""));
        assertThat(read(SPEC_PATH)).isEqualTo(before);

        assertThat(ok("requirement_create",
                child("Sum numbers from a comma separated string", SUM_STORY, SUM_CRITERION, "  ")))
            .containsEntry("id", "REQ-002").containsEntry("written", true);
    }

    @Test
    void brokenProjectStateIsARefusalNotACrash() {
        write(SPEC_PATH, "not json");
        write("features/broken.feature", "not gherkin");

        assertThat(refused("list_requirements", Map.of())).contains("not readable JSON");
        assertThat(refused("feature_list", Map.of())).contains("not valid Gherkin");
    }

    @Test
    void markingImplementedIsGatedOnAGreenRunAndATaggedScenario() throws IOException {
        assertThat(refused("requirement_mark_implemented", Map.of("id", "REQ-001"))).contains("GREEN", "START");
        assertThat(read(SPEC_PATH)).isEqualTo(SPEC);

        write(".spec/state.json", "{\"instructions\": \"\", \"currentSession\": \"s1\", "
                + "\"sessions\": {\"s1\": {\"entries\": [{\"phase\": \"GREEN\"}]}}}");
        Files.delete(this.root.resolve("features/calc.feature"));
        assertThat(refused("requirement_mark_implemented", Map.of("id", "REQ-001")))
            .contains("No scenario is tagged @REQ-001");

        write("features/calc.feature", FEATURE);
        assertThat(ok("requirement_mark_implemented", Map.of("id", "REQ-001"))).containsEntry("id", "REQ-001")
            .containsEntry("status", "implemented").containsEntry("written", true);
    }

    @Test
    void theToolSchemasRequireTheDocumentedArguments() {
        Map<String, Object> required = new LinkedHashMap<>();
        server().tools().forEach(tool -> required.put((String) tool.get("name"),
                ((Map<?, ?>) tool.get("inputSchema")).get("required")));
        assertThat(required).containsEntry("requirement_mark_implemented", List.of("id"))
            .containsEntry("requirement_reword", List.of("id"))
            .containsEntry("get_requirement", List.of("id"))
            .containsEntry("refine_requirement", List.of("id"))
            .containsEntry("requirement_update", List.of("id"))
            .containsEntry("requirement_delete", List.of("id"))
            .containsEntry("requirement_decide", List.of("id"))
            .containsEntry("feature_read", List.of("path"))
            .containsEntry("include_add", List.of("path"))
            .containsEntry("feature_create", List.of("path", "name"))
            .containsEntry("scenario_add", List.of("feature", "req", "name", "steps"))
            .containsEntry("scenario_update", List.of("feature", "name"))
            .containsEntry("scenario_delete", List.of("feature", "name"))
            .containsEntry("source_outline", List.of("unit"))
            .containsEntry("source_read", List.of("unit", "path"))
            .containsEntry("stub_methods_add", List.of("unit", "type", "methods"));
        assertThat(required.get("requirement_create")).isNull();
        assertThat(required.get("list_requirements")).isNull();
        assertThat(required.get("run_tests")).isNull();
        assertThat(required.get("security_inspect")).isNull();
    }

    @Test
    void theToolsListedAreTheCapturedDefinitionsWordForWord() throws IOException {
        try (InputStream captured = McpConformanceTest.class.getResourceAsStream("/spec-tools.json")) {
            assertThat(server().tools()).isEqualTo(JSON.readValue(captured,
                    new TypeReference<List<Map<String, Object>>>() {
                    }));
        }
    }

    private PipedSpecServer server() {
        if (this.server == null) {
            try {
                this.server = new PipedSpecServer(this.root);
            }
            catch (IOException ex) {
                throw new UncheckedIOException(ex);
            }
        }
        return this.server;
    }

    private Object reply(String tool, Map<String, Object> arguments) {
        PipedSpecServer.Reply reply = server().call(tool, arguments);
        assertThat(reply.isError()).as(reply.text()).isFalse();
        return JSON.readValue(reply.text(), Object.class);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> ok(String tool, Map<String, Object> arguments) {
        return (Map<String, Object>) reply(tool, arguments);
    }

    private String refused(String tool, Map<String, Object> arguments) {
        PipedSpecServer.Reply reply = server().call(tool, arguments);
        assertThat(reply.isError()).as(reply.text()).isTrue();
        return reply.text();
    }

    private static Map<String, Object> child(String title, String story, String criterion, String by) {
        return Map.of("title", title, "story", story, "acceptance_criteria", List.of(criterion), "parent", "ASK-001",
                "by", by);
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> rows(Object value) {
        return (List<Map<String, Object>>) value;
    }

    @SuppressWarnings("unchecked")
    private static List<String> texts(Object value) {
        return (List<String>) value;
    }

    private void write(String path, String content) {
        try {
            Path file = this.root.resolve(path);
            Files.createDirectories(file.getParent());
            Files.writeString(file, content);
        }
        catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    private String read(String path) {
        try {
            return Files.readString(this.root.resolve(path));
        }
        catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }
}
