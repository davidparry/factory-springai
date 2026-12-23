package com.davidparry.factory.adapter.human;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.HumanOutcome;
import com.davidparry.factory.domain.delivery.RequirementRevision;
import com.davidparry.factory.domain.memory.TextDigest;
import com.davidparry.factory.domain.run.HumanRequest;
import com.networknt.schema.Schema;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.cfg.JsonNodeFeature;
import tools.jackson.databind.json.JsonMapper;

/**
 * Reads a person's answer against the schema its request was opened with. A valid answer yields
 * its outcome, its text fields as the note a rerun's agent sees, the answer itself with its keys
 * sorted, and that form's SHA-256, which tells a repeated submission from a different one.
 */
public final class AnswerReader {

    private static final JsonMapper SORTED = JsonMapper.builder().enable(JsonNodeFeature.WRITE_PROPERTIES_SORTED)
            .build();

    private final Map<String, Schema> schemas = new ConcurrentHashMap<>();

    /** {@code body}, read against {@code request}'s schema. */
    public Read read(HumanRequest request, String body) {
        Objects.requireNonNull(request, "request");
        JsonNode answer;
        try {
            answer = JsonSchemas.JSON.readTree(body == null ? "" : body);
        }
        catch (JacksonException ex) {
            return invalid("json", "the answer is not JSON");
        }
        if (!answer.isObject()) {
            return invalid("type", "the answer is a JSON object");
        }
        Schema schema = this.schemas.computeIfAbsent(request.schema(),
                text -> JsonSchemas.compile(JsonSchemas.JSON.readTree(text)));
        List<AnswerProblem> problems = JsonSchemas.problems(schema, answer);
        if (!problems.isEmpty()) {
            return new Read.Invalid(problems);
        }
        String outcome = answer.path(AnswerForm.OUTCOME).asString();
        String note = note(answer, request);
        if (HumanOutcome.NEEDS_INFO.code().equals(outcome)
                && AgentId.DEVELOPMENT_IMPLEMENT.value().equals(request.agent()) && "output".equals(request.rule())
                && RequirementRevision.replacementCriteria(note).isEmpty()) {
            return new Read.Invalid(List.of(new AnswerProblem("/comment", "criteria",
                    RequirementRevision.CRITERIA_REQUIRED)));
        }
        String canonical = SORTED.writeValueAsString(answer);
        return new Read.Valid(outcome, note, canonical, TextDigest.sha256(canonical));
    }

    private static Read invalid(String keyword, String message) {
        return new Read.Invalid(List.of(new AnswerProblem("", keyword, message)));
    }

    /** The answer's filled text fields: the one value alone, or each as {@code title: value}. */
    private static String note(JsonNode answer, HumanRequest request) {
        JsonNode properties = JsonSchemas.JSON.readTree(request.schema()).path("properties");
        List<String[]> texts = new ArrayList<>();
        for (Map.Entry<String, JsonNode> field : answer.properties()) {
            if (!AnswerForm.OUTCOME.equals(field.getKey()) && field.getValue().isString()
                    && !field.getValue().asString().isBlank()) {
                String title = properties.path(field.getKey()).path("title").asString(field.getKey());
                texts.add(new String[] { title, field.getValue().asString().strip() });
            }
        }
        if (texts.size() == 1) {
            return texts.getFirst()[1];
        }
        List<String> lines = new ArrayList<>();
        texts.forEach(text -> lines.add(text[0] + ": " + text[1]));
        return String.join("\n", lines);
    }

    /** What a submitted answer turned out to be. */
    public sealed interface Read {

        /**
         * @param note the answer's text, empty when it has none
         * @param answer the answer as JSON, keys sorted
         * @param fingerprint the SHA-256 of {@code answer}
         */
        record Valid(String outcome, String note, String answer, String fingerprint) implements Read {
        }

        record Invalid(List<AnswerProblem> problems) implements Read {

            public Invalid {
                problems = List.copyOf(problems);
            }
        }
    }
}
