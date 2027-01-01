package com.davidparry.factory.domain.agent;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class RetryNotesTest {

    @Test
    void eachSemanticReasonTellsTheModelWhatToChange() {
        assertThat(note("output-truncated", "")).contains("cut off at the output limit");
        assertThat(note("schema-invalid", "$.ready: is missing\n  but required"))
                .isEqualTo("Your previous answer was rejected ($.ready: is missing but required); "
                        + "follow the JSON schema exactly.");
        assertThat(note("unparseable", "")).isEqualTo(note("empty-output", "")).contains("could not be read");
        assertThat(note("tool-limit", "")).contains("too many tool calls");
        assertThat(note("tool-minimum", "board 0/1")).contains("board 0/1").contains("call them before you answer");
        assertThat(note("unknown-tool", "Offered tools: lookup")).contains("Offered tools: lookup")
                .contains("use an offered tool");
        assertThat(note("traceability", "t1 cites REQ-1, which no component cites; cite one of AC-1"))
                .isEqualTo("Your previous answer did not match the component draft (t1 cites REQ-1, which no "
                        + "component cites; cite one of AC-1); answer again with the ids the draft cites.");
    }

    @Test
    void aLongDetailIsCutToItsLimit() {
        String note = note("schema-invalid", "x".repeat(RetryNotes.DETAIL_LIMIT + 50));

        assertThat(note).isEqualTo("Your previous answer was rejected (" + "x".repeat(RetryNotes.DETAIL_LIMIT - 1)
                + "…); follow the JSON schema exactly.");
    }

    @Test
    void aReasonWithoutItsOwnNoteIsNamed() {
        assertThat(note("unexpected-finish", "")).isEqualTo(
                "Your previous answer could not be used (unexpected-finish); answer again in full.");
        assertThat(note("written-by-a-newer-build", "")).contains("(written-by-a-newer-build)");
    }

    @Test
    void onlyASemanticFailureGetsANote() {
        assertThat(RetryNotes.forFailure(new StepFailure.Transient(ReasonCode.RATE_LIMITED, ""))).isNull();
        assertThat(RetryNotes.forFailure(new StepFailure.Fatal("http-418", ""))).isNull();
        assertThat(RetryNotes.forFailure(new StepFailure.Fatal(ReasonCode.TOOL_MINIMUM, "board 0/1"))).isNull();
    }

    private static String note(String reason, String detail) {
        return RetryNotes.forFailure(new StepFailure.Semantic(reason, detail));
    }
}
