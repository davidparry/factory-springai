package com.davidparry.factory.adapter.agent;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

import com.networknt.schema.Error;
import com.networknt.schema.Schema;
import com.networknt.schema.SchemaRegistry;
import com.networknt.schema.SpecificationVersion;
import org.springframework.ai.converter.CompositeResponseTextCleaner;
import org.springframework.ai.converter.MarkdownCodeBlockCleaner;
import org.springframework.ai.converter.ResponseTextCleaner;
import org.springframework.ai.converter.ThinkingTagCleaner;
import org.springframework.ai.converter.WhitespaceCleaner;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Checks the final reply against the output's JSON schema once schema repairs are over. Spring
 * AI's validation advisor hands back the last invalid reply when its repairs run out, without
 * saying so; this is how the agent finds out.
 *
 * <p>Problems are reported by location and keyword only. The values are the model's output and
 * must not reach a log line or the board.
 */
final class OutputValidator {

    private static final int MAX_PROBLEMS = 5;

    /** The cleaning {@code BeanOutputConverter} applies before parsing, so both read the same JSON. */
    private static final ResponseTextCleaner CLEANER = CompositeResponseTextCleaner.builder()
            .addCleaner(new WhitespaceCleaner())
            .addCleaner(new ThinkingTagCleaner())
            .addCleaner(new MarkdownCodeBlockCleaner())
            .addCleaner(new WhitespaceCleaner())
            .build();

    private final JsonMapper mapper;

    private final Schema schema;

    OutputValidator(JsonMapper mapper, String jsonSchema) {
        this.mapper = Objects.requireNonNull(mapper, "mapper");
        this.schema = SchemaRegistry.withDefaultDialect(SpecificationVersion.DRAFT_2020_12)
                .getSchema(mapper.readTree(jsonSchema));
    }

    /** Empty when the reply is valid. */
    Optional<String> problems(String reply) {
        String cleaned = reply == null ? null : CLEANER.clean(reply);
        if (cleaned == null || cleaned.isBlank()) {
            return Optional.of("the reply was empty");
        }
        JsonNode instance;
        try {
            instance = this.mapper.readTree(cleaned);
        }
        catch (JacksonException ex) {
            return Optional.of("the reply is not JSON");
        }
        List<Error> errors = this.schema.validate(instance);
        if (errors.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(errors.stream().limit(MAX_PROBLEMS).map(OutputValidator::describe)
                .collect(Collectors.joining("; ")));
    }

    private static String describe(Error error) {
        String where = String.valueOf(error.getInstanceLocation());
        if ("required".equals(error.getKeyword()) && error.getProperty() != null) {
            return where + " is missing " + error.getProperty();
        }
        return where + " fails " + error.getKeyword();
    }
}
