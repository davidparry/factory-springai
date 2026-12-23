package com.davidparry.factory.adapter.readiness;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.spec.McpSchema.CallToolRequest;
import io.modelcontextprotocol.spec.McpSchema.CallToolResult;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentObserver;

/**
 * The calls the factory makes on a checkout's spec server itself, through {@link McpCalls}: it
 * records the person's request as an ask, puts a new file in the catalog, writes each requirement of
 * a step's reply under the ask, takes an attempt's writes back and sets aside the proposals they leave
 * pending, validates the catalog, and records a person's confirmation. Only
 * {@link #confirm} sends {@code by: user}, and the caller makes it only for a person's recorded
 * approval. Every other write leaves {@code by} to the server's default, {@code automatic}, so its
 * deterministic review decides what it accepts. A reply the server marks as an error, or one that
 * is not the JSON the server answers with, is {@link Refused}, in the server's own words.
 */
public final class SpecCalls {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private SpecCalls() {
    }

    /** Records {@code request} as an ask in {@code file}, relative to the checkout, or in the root when it is blank. */
    public static String ask(McpSyncClient client, String request, String file, AgentId step, AgentObserver observer) {
        Map<String, Object> arguments = new LinkedHashMap<>();
        arguments.put("request", request);
        if (file != null && !file.isBlank()) {
            arguments.put("file", file);
        }
        return call(client, "requirement_create", arguments, step, observer).path("id").asString("");
    }

    /**
     * Writes one requirement derived from {@code parent}, or standing alone when it is blank, in
     * {@code file}, or the root when that is blank; its id.
     */
    public static String create(McpSyncClient client, String parent, String title, String story, List<String> criteria,
            String file, AgentId step, AgentObserver observer) {
        Map<String, Object> arguments = new LinkedHashMap<>();
        if (!parent.isBlank()) {
            arguments.put("parent", parent);
        }
        arguments.put("title", title);
        arguments.put("story", story);
        arguments.put("acceptance_criteria", List.copyOf(criteria));
        if (file != null && !file.isBlank()) {
            arguments.put("file", file);
        }
        return call(client, "requirement_create", arguments, step, observer).path("id").asString("");
    }

    /** Changes a requirement's criteria without claiming that the new wording has been confirmed. */
    public static void reword(McpSyncClient client, String id, List<String> criteria, AgentId step,
            AgentObserver observer) {
        call(client, "requirement_reword", Map.of("id", id, "acceptance_criteria", criteria), step, observer);
    }

    /**
     * Removes {@code id}. An ask goes together with every requirement derived from it; a derived
     * requirement leaves its proposal on the ask pending.
     */
    public static void delete(McpSyncClient client, String id, boolean ask, AgentId step, AgentObserver observer) {
        call(client, "requirement_delete", ask ? Map.of("id", id, "cascade", true) : Map.of("id", id), step, observer);
    }

    /** Sets {@code ask}'s proposals in {@code numbers} aside for {@code reason}, so they no longer hold it back. */
    public static void exclude(McpSyncClient client, String ask, List<Integer> numbers, String reason, AgentId step,
            AgentObserver observer) {
        List<Map<String, Object>> excluded = numbers.stream()
                .map(number -> Map.<String, Object>of("number", number, "reason", reason)).toList();
        call(client, "requirement_decide", Map.of("id", ask, "exclude", excluded), step, observer);
    }

    /**
     * Puts {@code file}, relative to the checkout, in its catalog: the server writes it as an empty spec
     * when it is not there and lists it in the root's includes. A file included already is left alone.
     */
    public static void include(McpSyncClient client, String file, AgentId step, AgentObserver observer) {
        call(client, "include_add", Map.of("path", file), step, observer);
    }

    /** The issues {@code validate_spec} finds in the catalog and every file it includes; empty when it is valid. */
    public static List<String> validate(McpSyncClient client, AgentId step, AgentObserver observer) {
        JsonNode reply = call(client, "validate_spec", Map.of(), step, observer);
        if (reply.path("valid").asBoolean(false)) {
            return List.of();
        }
        List<String> issues = strings(reply.path("issues"));
        return issues.isEmpty() ? List.of("validate_spec found the catalog invalid and named no issue") : issues;
    }

    /**
     * Records a person's approval of {@code ask} as it stands: each proposal in {@code accept} is
     * accepted, so the requirement it became is marked accepted by {@code user}, and the decomposition
     * is marked complete and confirmed.
     */
    public static Standing confirm(McpSyncClient client, String ask, List<Integer> accept, AgentId step,
            AgentObserver observer) {
        Map<String, Object> arguments = new LinkedHashMap<>();
        arguments.put("id", ask);
        if (!accept.isEmpty()) {
            arguments.put("accept", List.copyOf(accept));
        }
        arguments.put("complete", true);
        arguments.put("confirmed", true);
        arguments.put("by", "user");
        return Standing.of(call(client, "requirement_decide", arguments, step, observer));
    }

    /** The JSON object {@code tool} answers with; {@link Refused} when the server marks it an error or sends other text. */
    static JsonNode call(McpSyncClient client, String tool, Map<String, Object> arguments, AgentId step,
            AgentObserver observer) {
        CallToolResult result = McpCalls.call(client, new CallToolRequest(tool, arguments), step, observer);
        String text = GitCalls.text(result);
        if (Boolean.TRUE.equals(result.isError())) {
            throw new Refused(text.isBlank() ? "The spec server refused " + tool + "." : text);
        }
        try {
            JsonNode reply = JSON.readTree(text);
            if (reply.isObject()) {
                return reply;
            }
        }
        catch (JacksonException ex) {
            // Not the JSON the server answers with; refused below with what it said.
        }
        throw new Refused("The spec server answered " + tool + " with " + (text.isBlank() ? "nothing" : text) + ".");
    }

    static List<String> strings(JsonNode array) {
        List<String> values = new ArrayList<>();
        array.forEach(value -> values.add(value.asString("")));
        return List.copyOf(values);
    }

    /**
     * An ask as the spec server judges it: whether it is ready, the proposals still pending, its open
     * questions, why it is not ready, and the server's next step.
     */
    public record Standing(boolean ready, List<Integer> pending, List<String> questions, List<String> reasons,
            String nextStep) {

        public Standing {
            pending = List.copyOf(pending);
            questions = List.copyOf(questions);
            reasons = List.copyOf(reasons);
        }

        static Standing of(JsonNode reply) {
            List<Integer> pending = new ArrayList<>();
            reply.path("pending").forEach(number -> pending.add(number.asInt()));
            List<String> questions = new ArrayList<>();
            reply.path("openQuestions").forEach(question -> questions.add(question.isObject()
                    ? question.path("number").asInt() + ": " + question.path("text").asString("")
                    : question.asString("")));
            return new Standing(reply.path("ready").asBoolean(false), pending, questions,
                    strings(reply.path("reasons")), reply.path("nextStep").asString(""));
        }
    }

    /** The spec server refused a call, or answered it with something that is not its JSON reply. */
    public static final class Refused extends IllegalStateException {

        private static final long serialVersionUID = 1L;

        Refused(String message) {
            super(message);
        }
    }
}
