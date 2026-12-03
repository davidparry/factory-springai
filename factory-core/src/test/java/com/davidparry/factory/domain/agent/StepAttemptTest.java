package com.davidparry.factory.domain.agent;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.testsupport.JsonFixtures;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

class StepAttemptTest {

    private static final StepKey STEP = new StepKey("readiness#1");

    /** A success keeps its output and model through the JSON a run's snapshot stores. */
    @Test
    void aSuccessKeepsItsOutputAndModelThroughJson() {
        StepAttempt record = StepAttempt.succeeded(STEP, AgentId.READINESS, 2, "ReadinessVerdict",
                "{\"status\":\"READY\"}", "claude-sonnet-5-5");

        StepAttempt read = JsonFixtures.MAPPER.readValue(JsonFixtures.MAPPER.writeValueAsString(record),
                StepAttempt.class);

        assertThat(read).isEqualTo(record);
        assertThat(read.succeeded()).isTrue();
        assertThat(read.failure()).isNull();
        assertThat(read.number()).isEqualTo(2);
    }

    @Test
    void aFailureRebuildsItsClassAndItsTextStaysOutOfToString() {
        StepAttempt failed = StepAttempt.failed(STEP, AgentId.READINESS, 1,
                new StepFailure.Semantic("output-truncated", "the reply hit max_tokens"), null);
        StepAttempt done = StepAttempt.succeeded(STEP, AgentId.READINESS, 1, "String", "secret requirement text",
                "qwen3:8b");

        assertThat(failed.failure()).isEqualTo(new StepFailure.Semantic("output-truncated", "the reply hit max_tokens"));
        assertThat(failed.model()).isEmpty();
        assertThat(failed.toString()).contains("semantic:output-truncated");
        assertThat(done.toString()).contains("result=SUCCEEDED", "failure=none", "qwen3:8b")
                .doesNotContain("secret");
    }

    @Test
    void anAttemptNeedsItsNumberAndWhatItsResultNeeds() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new StepAttempt("s", "a", 0, StepAttempt.Result.FAILED, "fatal", "x", null, null,
                        null, null))
                .withMessage("Attempts are numbered from 1, not 0");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new StepAttempt("s", "a", 1, StepAttempt.Result.FAILED, null, null, null, null, null,
                        null))
                .withMessage("A failed attempt needs its failure");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new StepAttempt("s", "a", 1, StepAttempt.Result.SUCCEEDED, null, null, null, null,
                        null, null))
                .withMessage("A successful attempt needs its output");
        assertThatNullPointerException()
                .isThrownBy(() -> new StepAttempt("s", "a", 1, null, null, null, null, null, null, null))
                .withMessage("result");
    }
}
