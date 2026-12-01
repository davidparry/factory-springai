package com.davidparry.factory.adapter.human;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.JsonNodeFactory;
import tools.jackson.databind.node.ObjectNode;

/**
 * The form a person answers a request with, as a JSON Schema and an RJSF uiSchema. The answer
 * always carries an {@code outcome}, which the page's buttons set, and the fields a rule's
 * {@code answer.properties} lists; with none listed it carries one comment, which a needs-info
 * answer must fill. {@code required-for} names, for an outcome, the fields that answer must fill.
 * No field outside the schema is accepted.
 *
 * @param schema the answer's JSON Schema, draft 2020-12
 * @param ui the uiSchema the page renders the fields with
 */
public record AnswerForm(String schema, String ui) {

    public static final String OUTCOME = "outcome";

    public static final String COMMENT = "comment";

    static final Set<String> WIDGETS = Set.of("text", "textarea", "select", "radio", "checkbox", "checkboxes",
            "updown", "range", "date");

    private static final Pattern FIELD = Pattern.compile("[A-Za-z][A-Za-z0-9_-]{0,63}");

    private static final int COMMENT_LENGTH = 4000;

    public AnswerForm {
        Objects.requireNonNull(schema, "schema");
        Objects.requireNonNull(ui, "ui");
    }

    /**
     * The form for a rule that offers {@code outcomes}. {@code properties} is the rule's
     * {@code answer.properties}, or {@code null} for the default comment.
     */
    public static AnswerForm of(List<String> outcomes, JsonNode properties, Map<String, List<String>> requiredFor,
            Map<String, Hint> hints) {
        Objects.requireNonNull(outcomes, "outcomes");
        requiredFor = requiredFor == null ? Map.of() : requiredFor;
        hints = hints == null ? Map.of() : hints;
        JsonNodeFactory nodes = JsonNodeFactory.instance;
        ObjectNode fields = properties == null ? defaultFields() : fields(properties);
        if (properties == null && requiredFor.isEmpty() && outcomes.contains("needs-info")) {
            requiredFor = Map.of("needs-info", List.of(COMMENT));
        }
        if (properties == null && hints.isEmpty()) {
            hints = Map.of(COMMENT, new Hint("textarea", "What the agent should change, or why", null));
        }
        ObjectNode schema = nodes.objectNode();
        schema.put("$schema", JsonSchemas.DIALECT);
        schema.put("type", "object");
        ObjectNode all = schema.putObject("properties");
        ObjectNode outcome = all.putObject(OUTCOME);
        outcome.put("type", "string");
        outcome.put("title", "Decision");
        ArrayNode offered = outcome.putArray("enum");
        outcomes.forEach(offered::add);
        all.setAll(fields);
        schema.putArray("required").add(OUTCOME);
        schema.put("additionalProperties", false);
        ArrayNode conditions = nodes.arrayNode();
        for (Map.Entry<String, List<String>> required : requiredFor.entrySet()) {
            conditions.add(condition(required.getKey(), required.getValue(), outcomes, fields));
        }
        if (!conditions.isEmpty()) {
            schema.set("allOf", conditions);
        }
        JsonSchemas.compile(schema);
        return new AnswerForm(JsonSchemas.JSON.writeValueAsString(schema), ui(fields, hints));
    }

    private static ObjectNode defaultFields() {
        ObjectNode fields = JsonNodeFactory.instance.objectNode();
        ObjectNode comment = fields.putObject(COMMENT);
        comment.put("type", "string");
        comment.put("title", "Note for the agent");
        comment.put("maxLength", COMMENT_LENGTH);
        return fields;
    }

    private static ObjectNode fields(JsonNode properties) {
        if (!properties.isObject() || properties.isEmpty()) {
            throw new IllegalArgumentException("answer.properties is a mapping of field names to JSON Schemas");
        }
        ObjectNode fields = JsonNodeFactory.instance.objectNode();
        for (Map.Entry<String, JsonNode> field : properties.properties()) {
            String name = field.getKey();
            if (OUTCOME.equals(name)) {
                throw new IllegalArgumentException("answer.properties cannot name outcome, which the buttons set");
            }
            if (!FIELD.matcher(name).matches()) {
                throw new IllegalArgumentException("answer field " + name
                        + " is a letter then up to 63 letters, digits, - or _");
            }
            if (!field.getValue().isObject()) {
                throw new IllegalArgumentException("answer field " + name + " is a JSON Schema mapping");
            }
            fields.set(name, field.getValue());
        }
        return fields;
    }

    private static ObjectNode condition(String outcome, List<String> names, List<String> outcomes, ObjectNode fields) {
        if (!outcomes.contains(outcome)) {
            throw new IllegalArgumentException("answer.required-for names " + outcome + ", which the rule does not offer;"
                    + " it offers " + outcomes);
        }
        if (names == null || names.isEmpty()) {
            throw new IllegalArgumentException("answer.required-for." + outcome + " lists at least one field");
        }
        JsonNodeFactory nodes = JsonNodeFactory.instance;
        ObjectNode condition = nodes.objectNode();
        ObjectNode when = condition.putObject("if");
        when.putObject("properties").putObject(OUTCOME).put("const", outcome);
        when.putArray("required").add(OUTCOME);
        ObjectNode then = condition.putObject("then");
        ArrayNode required = then.putArray("required");
        ObjectNode filled = nodes.objectNode();
        for (String name : names) {
            JsonNode field = fields.get(name);
            if (field == null) {
                throw new IllegalArgumentException("answer.required-for." + outcome + " names " + name
                        + ", which is not an answer field; the fields are " + names(fields));
            }
            required.add(name);
            if ("string".equals(field.path("type").asString(""))) {
                filled.putObject(name).put("minLength", 1).put("pattern", "\\S");
            }
        }
        if (!filled.isEmpty()) {
            then.set("properties", filled);
        }
        return condition;
    }

    private static String ui(ObjectNode fields, Map<String, Hint> hints) {
        ObjectNode ui = JsonNodeFactory.instance.objectNode();
        ui.putObject(OUTCOME).put("ui:widget", "hidden");
        for (Map.Entry<String, Hint> hint : hints.entrySet()) {
            if (!fields.has(hint.getKey())) {
                throw new IllegalArgumentException("ui names " + hint.getKey() + ", which is not an answer field;"
                        + " the fields are " + names(fields));
            }
            ObjectNode field = ui.putObject(hint.getKey());
            Hint value = hint.getValue();
            if (value.widget() != null) {
                field.put("ui:widget", value.widget());
            }
            if (value.placeholder() != null) {
                field.put("ui:placeholder", value.placeholder());
            }
            if (value.help() != null) {
                field.put("ui:help", value.help());
            }
        }
        ui.putObject("ui:submitButtonOptions").put("norender", true);
        return JsonSchemas.JSON.writeValueAsString(ui);
    }

    private static List<String> names(ObjectNode fields) {
        List<String> names = new ArrayList<>();
        fields.properties().forEach(field -> names.add(field.getKey()));
        return names;
    }

    /**
     * How the page shows one field.
     *
     * @param widget one of {@code text}, {@code textarea}, {@code select}, {@code radio},
     *        {@code checkbox}, {@code checkboxes}, {@code updown}, {@code range} or {@code date}
     */
    public record Hint(String widget, String placeholder, String help) {

        public Hint {
            if (widget != null && !WIDGETS.contains(widget)) {
                throw new IllegalArgumentException("ui widget " + widget + " is not one of "
                        + WIDGETS.stream().sorted().toList());
            }
        }
    }
}
