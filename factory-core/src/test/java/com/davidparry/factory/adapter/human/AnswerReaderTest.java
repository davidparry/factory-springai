package com.davidparry.factory.adapter.human;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.memory.TextDigest;
import com.davidparry.factory.domain.run.HumanRequest;
import tools.jackson.databind.JsonNode;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class AnswerReaderTest {

    private static final List<String> REVIEW = List.of("approve", "needs-info", "reject");

    private final AnswerReader reader = new AnswerReader();

    @Test
    void theDefaultFormTakesAnOutcomeAndAnOptionalNote() {
        HumanRequest request = request(AnswerForm.of(REVIEW, null, null, null));

        AnswerReader.Read approve = this.reader.read(request, "{\"outcome\":\"approve\"}");
        AnswerReader.Read note = this.reader.read(request, "{\"comment\":\"  Split the ledger  \",\"outcome\":\"reject\"}");

        assertThat(approve).isEqualTo(new AnswerReader.Read.Valid("approve", "", "{\"outcome\":\"approve\"}",
                TextDigest.sha256("{\"outcome\":\"approve\"}")));
        assertThat(note).isInstanceOfSatisfying(AnswerReader.Read.Valid.class, valid -> {
            assertThat(valid.outcome()).isEqualTo("reject");
            assertThat(valid.note()).isEqualTo("Split the ledger");
        });
    }

    @Test
    void needsInfoNeedsANoteThatIsNotJustSpace() {
        HumanRequest request = request(AnswerForm.of(REVIEW, null, null, null));

        assertThat(problems(this.reader.read(request, "{\"outcome\":\"needs-info\"}")))
                .containsExactly("/comment required");
        assertThat(problems(this.reader.read(request, "{\"outcome\":\"needs-info\",\"comment\":\"   \"}")))
                .containsExactly("/comment pattern");
        assertThat(this.reader.read(request, "{\"outcome\":\"needs-info\",\"comment\":\"Why?\"}"))
                .isInstanceOf(AnswerReader.Read.Valid.class);
    }

    @Test
    void aRequirementBlockerNeedsReplacementCriteriaWhileADevelopmentFailureAcceptsAClarification() {
        HumanRequest blocker = developmentRequest("review", "output");
        String note = "{\"outcome\":\"needs-info\",\"comment\":\"Please clarify which currency applies.\"}";

        assertThat(problems(this.reader.read(blocker, note))).containsExactly("/comment criteria");
        assertThat(this.reader.read(developmentRequest("failure", "failed"), note))
                .isInstanceOf(AnswerReader.Read.Valid.class);
        assertThat(this.reader.read(blocker, "{\"outcome\":\"reject\",\"comment\":\"Not ready\"}"))
                .isInstanceOf(AnswerReader.Read.Valid.class);
        assertThat(this.reader.read(blocker, """
                {"outcome":"needs-info","comment":"Given a EUR charge, when accepted, then store it.\\n\\nGiven a USD charge, when refused, then omit it."}
                """)).isInstanceOf(AnswerReader.Read.Valid.class);
    }

    @Test
    void anAnswerOutsideTheFormIsInvalidWithPointersToTheFields() {
        HumanRequest request = request(AnswerForm.of(REVIEW, null, null, null));

        assertThat(problems(this.reader.read(request, "{\"outcome\":\"ship-it\"}"))).containsExactly("/outcome enum");
        assertThat(problems(this.reader.read(request, "{}"))).containsExactly("/outcome required");
        assertThat(problems(this.reader.read(request, "{\"outcome\":\"approve\",\"extra\":1}")))
                .containsExactly(" additionalProperties");
        assertThat(problems(this.reader.read(request, "{\"outcome\":\"approve\",\"comment\":\""
                + "x".repeat(4001) + "\"}"))).containsExactly("/comment maxLength");
        assertThat(problems(this.reader.read(request, "not json"))).containsExactly(" json");
        assertThat(problems(this.reader.read(request, null))).containsExactly(" type");
        assertThat(problems(this.reader.read(request, "[\"approve\"]"))).containsExactly(" type");
        assertThat(((AnswerReader.Read.Invalid) this.reader.read(request, "not json")).problems().getFirst()
                .message()).isEqualTo("the answer is not JSON");
    }

    @Test
    void aPacksOwnFieldsAreCheckedAndTheirTextBecomesTheNote() {
        JsonNode properties = JsonSchemas.JSON.readTree("""
                {"reviewer": {"type": "string", "title": "Reviewer"},
                 "why": {"type": "string"},
                 "severity": {"type": "integer", "minimum": 1, "maximum": 3}}
                """);
        HumanRequest request = request(AnswerForm.of(REVIEW, properties, Map.of("reject", List.of("why",
                "severity")), Map.of("why", new AnswerForm.Hint("textarea", null, "Tell the agent"))));

        AnswerReader.Read valid = this.reader.read(request,
                "{\"why\":\"Too coupled\",\"severity\":2,\"reviewer\":\"Ada\",\"outcome\":\"reject\"}");

        assertThat(valid).isInstanceOfSatisfying(AnswerReader.Read.Valid.class, read -> {
            assertThat(read.note()).isEqualTo("why: Too coupled\nReviewer: Ada");
            assertThat(read.answer())
                    .isEqualTo("{\"outcome\":\"reject\",\"reviewer\":\"Ada\",\"severity\":2,\"why\":\"Too coupled\"}");
        });
        assertThat(problems(this.reader.read(request, "{\"outcome\":\"reject\",\"why\":\"x\"}")))
                .containsExactly("/severity required");
        assertThat(problems(this.reader.read(request, "{\"outcome\":\"reject\",\"why\":\"x\",\"severity\":9}")))
                .containsExactly("/severity maximum");
        assertThat(this.reader.read(request, "{\"outcome\":\"approve\"}")).isInstanceOf(AnswerReader.Read.Valid.class);
    }

    @Test
    void anOutcomeRequiredForNothingIsRefusedAndAHintNeedNotNameAWidget() {
        Map<String, List<String>> requiredFor = new HashMap<>();
        requiredFor.put("reject", null);
        JsonNode properties = JsonSchemas.JSON.readTree("{\"why\": {\"type\": \"string\"}}");

        assertThatIllegalArgumentException().isThrownBy(() -> AnswerForm.of(REVIEW, properties, requiredFor, null))
                .withMessage("answer.required-for.reject lists at least one field");
        JsonNode ui = JsonSchemas.JSON.readTree(AnswerForm.of(REVIEW, properties, null,
                Map.of("why", new AnswerForm.Hint(null, "Say why", null))).ui());
        assertThat(ui.path("why").has("ui:widget")).isFalse();
        assertThat(ui.path("why").path("ui:placeholder").asString()).isEqualTo("Say why");
    }

    @Test
    void aBlankTextFieldIsLeftOutOfTheNote() {
        JsonNode properties = JsonSchemas.JSON.readTree("{\"why\": {\"type\": \"string\"}, \"who\": {\"type\": \"string\"}}");
        HumanRequest request = request(AnswerForm.of(REVIEW, properties, null, null));

        assertThat(this.reader.read(request, "{\"outcome\":\"reject\",\"why\":\"  \",\"who\":\"Ada\"}"))
                .isInstanceOfSatisfying(AnswerReader.Read.Valid.class,
                        read -> assertThat(read.note()).isEqualTo("Ada"));
    }

    @Test
    void theSameAnswerWithItsKeysInAnotherOrderHasTheSameFingerprint() {
        HumanRequest request = request(AnswerForm.of(REVIEW, null, null, null));

        AnswerReader.Read.Valid one = (AnswerReader.Read.Valid) this.reader.read(request,
                "{\"outcome\":\"reject\",\"comment\":\"No\"}");
        AnswerReader.Read.Valid two = (AnswerReader.Read.Valid) this.reader.read(request,
                "{ \"comment\" : \"No\", \"outcome\" : \"reject\" }");
        AnswerReader.Read.Valid three = (AnswerReader.Read.Valid) this.reader.read(request,
                "{\"outcome\":\"reject\",\"comment\":\"No!\"}");

        assertThat(one.fingerprint()).isEqualTo(two.fingerprint()).isNotEqualTo(three.fingerprint())
                .matches("[0-9a-f]{64}");
    }

    @Test
    void theFormHidesTheOutcomeAndItsSubmitButton() {
        AnswerForm form = AnswerForm.of(List.of("proceed", "reject"), null, null, null);
        JsonNode schema = JsonSchemas.JSON.readTree(form.schema());
        JsonNode ui = JsonSchemas.JSON.readTree(form.ui());

        assertThat(schema.path("$schema").asString()).isEqualTo(JsonSchemas.DIALECT);
        assertThat(schema.has("allOf")).isFalse();
        assertThat(ui.path("ui:submitButtonOptions").path("norender").asBoolean()).isTrue();
        assertThat(ui.path("comment").path("ui:placeholder").asString()).isEqualTo("What the agent should change, or why");
    }

    @Test
    void aFieldThatIsNotTextIsRequiredWithoutALengthCheck() {
        JsonNode properties = JsonSchemas.JSON.readTree("{\"ok\": {\"type\": \"boolean\"}}");
        AnswerForm form = AnswerForm.of(REVIEW, properties, Map.of("approve", List.of("ok")), null);
        JsonNode then = JsonSchemas.JSON.readTree(form.schema()).path("allOf").get(0).path("then");

        assertThat(then.path("required").toString()).isEqualTo("[\"ok\"]");
        assertThat(then.has("properties")).isFalse();
        assertThat(JsonSchemas.JSON.readTree(form.ui()).has("ok")).isFalse();
    }

    @Test
    void aFormIsRefusedWhenItsSchemaIsNotSound() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> AnswerForm.of(REVIEW, JsonSchemas.JSON.readTree("{\"a\": {\"minLength\": \"x\"}}"),
                        null, null))
                .withMessageStartingWith("the schema breaks JSON Schema 2020-12 at /properties/a/minLength: ");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> AnswerForm.of(REVIEW, JsonSchemas.JSON.readTree("{\"a\": {\"pattern\": \"(\"}}"),
                        null, null))
                .withMessageStartingWith("the schema does not compile: ");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> AnswerForm.of(REVIEW,
                        JsonSchemas.JSON.readTree("{\"a\": {\"$ref\": \"#/$defs/missing\"}}"), null, null))
                .withMessageStartingWith("the schema does not compile: ").withMessageContaining("/$defs/missing");
        assertThatIllegalArgumentException().isThrownBy(() -> AnswerForm.of(REVIEW, JsonSchemas.JSON.readTree("{}"),
                null, null)).withMessage("answer.properties is a mapping of field names to JSON Schemas");
    }

    private static List<String> problems(AnswerReader.Read read) {
        assertThat(read).isInstanceOf(AnswerReader.Read.Invalid.class);
        return ((AnswerReader.Read.Invalid) read).problems().stream()
                .map(problem -> problem.pointer() + " " + problem.keyword()).toList();
    }

    private static HumanRequest request(AnswerForm form) {
        List<String> outcomes = JsonSchemas.JSON.readTree(form.schema()).path("properties").path("outcome")
                .path("enum").valueStream().map(JsonNode::asString).toList();
        return new HumanRequest("request-1", "design.components", "design.components#1", "review", "always", 1, "",
                0, 4, "Review", "<p>Page</p>", form.schema(), form.ui(), outcomes, List.of("team"), 1_000, 2_000);
    }

    private static HumanRequest developmentRequest(String kind, String rule) {
        List<String> options = List.of("needs-info", "reject");
        AnswerForm form = AnswerForm.of(options, null, null, null);
        return new HumanRequest("request-2", "development.implement", "development.implement#1", kind, rule, 1, "",
                0, 4, "Review", "<p>Page</p>", form.schema(), form.ui(), options, List.of(), 1_000, 2_000);
    }
}
