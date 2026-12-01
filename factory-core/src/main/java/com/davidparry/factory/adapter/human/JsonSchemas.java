package com.davidparry.factory.adapter.human;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.networknt.schema.Error;
import com.networknt.schema.Schema;
import com.networknt.schema.SchemaLocation;
import com.networknt.schema.SchemaRegistry;
import com.networknt.schema.SpecificationVersion;
import com.networknt.schema.path.NodePath;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Compiles the JSON Schemas a pack writes for a person's decision: draft 2020-12, with every
 * {@code $ref} inside the schema itself, because a pack's schema never fetches from the network.
 * A schema is checked against the draft's meta-schema, which ships in the validator, and its
 * references are resolved when it compiles, so a mistake turns the pack away instead of a submit.
 */
final class JsonSchemas {

    static final JsonMapper JSON = JsonMapper.builder().build();

    static final String DIALECT = "https://json-schema.org/draft/2020-12/schema";

    private static final int MAX_PROBLEMS = 20;

    private static final Schema META = SchemaRegistry.withDefaultDialect(SpecificationVersion.DRAFT_2020_12)
            .getSchema(SchemaLocation.of(DIALECT));

    private JsonSchemas() {
    }

    /**
     * {@code schema} compiled; refused when it is not an object, names another dialect, refers
     * outside itself, breaks the meta-schema, or refers to a part of itself that is not there.
     */
    static Schema compile(JsonNode schema) {
        if (schema == null || !schema.isObject()) {
            throw new IllegalArgumentException("a schema is a mapping");
        }
        JsonNode dialect = schema.get("$schema");
        if (dialect != null && !DIALECT.equals(dialect.asString(""))) {
            throw new IllegalArgumentException("a schema uses " + DIALECT + ", not " + dialect);
        }
        refuseRemoteRefs(schema);
        List<AnswerProblem> broken = problems(META, schema);
        if (!broken.isEmpty()) {
            AnswerProblem first = broken.getFirst();
            throw new IllegalArgumentException("the schema breaks JSON Schema 2020-12 at "
                    + (first.pointer().isEmpty() ? "/" : first.pointer()) + ": " + first.message());
        }
        try {
            Schema compiled = SchemaRegistry.withDefaultDialect(SpecificationVersion.DRAFT_2020_12).getSchema(schema);
            compiled.initializeValidators();
            return compiled;
        }
        catch (RuntimeException ex) {
            throw new IllegalArgumentException("the schema does not compile: " + ex.getMessage(), ex);
        }
    }

    /** Where {@code instance} breaks {@code schema}, as JSON Pointer and a message; empty when it does not. */
    static List<AnswerProblem> problems(Schema schema, JsonNode instance) {
        List<AnswerProblem> problems = new ArrayList<>();
        for (Error error : schema.validate(instance)) {
            if (problems.size() == MAX_PROBLEMS) {
                break;
            }
            StringBuilder pointer = new StringBuilder();
            NodePath location = error.getInstanceLocation();
            for (int i = 0; location != null && i < location.getNameCount(); i++) {
                pointer.append('/').append(token(String.valueOf(location.getElement(i))));
            }
            if ("required".equals(error.getKeyword()) && error.getProperty() != null) {
                pointer.append('/').append(token(error.getProperty()));
            }
            problems.add(new AnswerProblem(pointer.toString(), error.getKeyword(), error.getMessage()));
        }
        return problems;
    }

    private static String token(String name) {
        return name.replace("~", "~0").replace("/", "~1");
    }

    private static void refuseRemoteRefs(JsonNode node) {
        if (node.isObject()) {
            for (Map.Entry<String, JsonNode> field : node.properties()) {
                if (("$ref".equals(field.getKey()) || "$dynamicRef".equals(field.getKey()))
                        && !field.getValue().asString("").startsWith("#")) {
                    throw new IllegalArgumentException("a schema refers only inside itself, so " + field.getKey()
                            + " starts with #, not " + field.getValue());
                }
                refuseRemoteRefs(field.getValue());
            }
        }
        else if (node.isArray()) {
            node.forEach(JsonSchemas::refuseRemoteRefs);
        }
    }
}
