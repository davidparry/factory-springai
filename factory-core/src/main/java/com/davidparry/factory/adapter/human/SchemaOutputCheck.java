package com.davidparry.factory.adapter.human;

import java.util.Objects;

import com.davidparry.factory.domain.agent.OutputCheck;
import com.networknt.schema.Schema;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;

/**
 * A rule's {@code when.output}: holds when the step's output, as JSON, matches the schema. An
 * output that is not JSON never matches.
 */
public final class SchemaOutputCheck implements OutputCheck {

    private final Schema schema;

    private SchemaOutputCheck(Schema schema) {
        this.schema = schema;
    }

    /** The check for {@code schema}; refused when the schema does not compile or refers outside itself. */
    public static SchemaOutputCheck of(JsonNode schema) {
        return new SchemaOutputCheck(JsonSchemas.compile(Objects.requireNonNull(schema, "schema")));
    }

    @Override
    public boolean matches(String output) {
        if (output == null || output.isBlank()) {
            return false;
        }
        JsonNode instance;
        try {
            instance = JsonSchemas.JSON.readTree(output);
        }
        catch (JacksonException ex) {
            return false;
        }
        return this.schema.validate(instance).isEmpty();
    }
}
