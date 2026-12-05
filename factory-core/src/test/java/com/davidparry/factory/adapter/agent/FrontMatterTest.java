package com.davidparry.factory.adapter.agent;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class FrontMatterTest {

    @Test
    void splitsYamlAttributesFromTheBody() {
        FrontMatter.Parsed parsed = FrontMatter.parse("""
                ---
                id: readiness
                model-role: decision
                ---
                You are the judge.
                """);
        assertThat(parsed.attributes()).containsEntry("id", "readiness").containsEntry("model-role", "decision");
        assertThat(parsed.body()).isEqualTo("You are the judge.");
    }

    @Test
    void aDocumentWithoutFrontMatterIsAllBody() {
        FrontMatter.Parsed parsed = FrontMatter.parse("Just prose.");
        assertThat(parsed.attributes()).isEmpty();
        assertThat(parsed.body()).isEqualTo("Just prose.");
    }

    @Test
    void aKeyWithoutAValueIsKeptForTheBinderToTreatAsUnset() {
        FrontMatter.Parsed parsed = FrontMatter.parse("---\nid:\ntitle: Probe\n---\nBody.");

        assertThat(parsed.attributes()).containsEntry("id", null).containsEntry("title", "Probe");
    }

    @Test
    void anUnclosedFenceIsRejected() {
        assertThatIllegalArgumentException().isThrownBy(() -> FrontMatter.parse("---\nid: x\n"))
                .withMessageContaining("closing");
    }

    @Test
    void frontMatterIsAMappingOrNothingAndTheDocumentMustExist() {
        assertThat(FrontMatter.parse("---\n~\n---\nBody.").attributes()).isEmpty();
        assertThat(FrontMatter.parse("---\n---\nBody.")).satisfies(parsed -> {
            assertThat(parsed.attributes()).isEmpty();
            assertThat(parsed.body()).isEqualTo("Body.");
        });
        assertThatIllegalArgumentException().isThrownBy(() -> FrontMatter.parse("---\n- one\n- two\n---\nBody."))
                .withMessageContaining("must be a YAML mapping");
        assertThatIllegalArgumentException().isThrownBy(() -> FrontMatter.parse(null))
                .withMessageContaining("Document text is required");
    }

    @Test
    void aParsedDocumentMissingItsPartsHasNone() {
        FrontMatter.Parsed parsed = new FrontMatter.Parsed(null, null);

        assertThat(parsed.attributes()).isEmpty();
        assertThat(parsed.body()).isEmpty();
    }
}
