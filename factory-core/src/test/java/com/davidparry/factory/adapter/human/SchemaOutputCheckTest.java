package com.davidparry.factory.adapter.human;

import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.memory.TextDigest;
import com.davidparry.factory.domain.run.RequestTokens;
import com.networknt.schema.Schema;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class SchemaOutputCheckTest {

    @Test
    void anOutputMatchesWhenItFitsTheSchema() {
        SchemaOutputCheck check = SchemaOutputCheck.of(JsonSchemas.JSON.readTree("""
                {"type": "object", "properties": {"risk": {"const": "high"}}, "required": ["risk"]}
                """));

        assertThat(check.matches("{\"risk\":\"high\",\"other\":1}")).isTrue();
        assertThat(check.matches("{\"risk\":\"low\"}")).isFalse();
        assertThat(check.matches("[]")).isFalse();
        assertThat(check.matches("{not json")).isFalse();
        assertThat(check.matches(null)).isFalse();
    }

    @Test
    void aSchemaRefersOnlyInsideItself() {
        Schema local = JsonSchemas.compile(JsonSchemas.JSON.readTree("""
                {"$defs": {"name": {"type": "string"}}, "items": {"$ref": "#/$defs/name"}}
                """));

        assertThat(JsonSchemas.problems(local, JsonSchemas.JSON.readTree("[\"a\", 2]")))
                .extracting(AnswerProblem::pointer).containsExactly("/1");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> JsonSchemas.compile(JsonSchemas.JSON.readTree("{\"$dynamicRef\": \"meta\"}")))
                .withMessage("a schema refers only inside itself, so $dynamicRef starts with #, not \"meta\"");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> JsonSchemas.compile(JsonSchemas.JSON.readTree("{\"anyOf\": [{\"$ref\": 1}]}")))
                .withMessageStartingWith("a schema refers only inside itself, so $ref starts with #");
        assertThatIllegalArgumentException().isThrownBy(() -> JsonSchemas.compile(null))
                .withMessage("a schema is a mapping");
    }

    @Test
    void problemsStopAtTwentyAndEscapeTheirPointers() {
        Schema schema = JsonSchemas.compile(JsonSchemas.JSON.readTree("""
                {"additionalProperties": {"type": "integer"}, "required": ["a/b~c"]}
                """));
        StringBuilder many = new StringBuilder("{");
        for (int i = 0; i < 30; i++) {
            many.append(i == 0 ? "" : ",").append("\"f").append(i).append("\":\"x\"");
        }

        assertThat(JsonSchemas.problems(schema, JsonSchemas.JSON.readTree(many.append('}').toString()))).hasSize(20);
        assertThat(JsonSchemas.problems(schema, JsonSchemas.JSON.readTree("{}")))
                .extracting(AnswerProblem::pointer).containsExactly("/a~1b~0c");
    }

    @Test
    void aLinkTokenIsARandomVersionFourGuidAndOnlyItsHashIsKept() {
        SecureRequestTokens tokens = new SecureRequestTokens();

        RequestTokens.Issued first = tokens.issue();
        RequestTokens.Issued again = tokens.reissue(first.request());

        assertThat(first.request()).matches("[0-9a-f-]{36}").isEqualTo(again.request());
        assertThat(first.token()).isNotEqualTo(again.token()).isNotEqualTo(first.request());
        assertThat(first.hash()).isEqualTo(TextDigest.sha256(first.token())).doesNotContain(first.token());
        assertThat(tokens.hash(first.token())).contains(first.hash());
        assertThat(tokens.hash(" " + first.token().toUpperCase() + " ")).contains(first.hash());
        assertThat(tokens.hash("00000000-0000-1000-8000-000000000000")).isEmpty();
        assertThat(tokens.hash("not-a-guid")).isEmpty();
        assertThat(tokens.hash(null)).isEqualTo(Optional.empty());
    }
}
