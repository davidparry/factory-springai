package com.davidparry.factory.domain.agent;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.memory.JsonMemoryCodec;
import com.davidparry.factory.domain.memory.MemoryEntry;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.testsupport.JsonFixtures;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class StepAttemptTest {

    /**
     * A success keeps its {@link AttemptReport}'s usage, cost and memory choice, and its output,
     * through a round trip in the board codec.
     */
    @Test
    void aSuccessKeepsItsCostItsChoiceAndItsOutputThroughTheBoardCodec() {
        AttemptContext attempt = AttemptContext.first(new StepKey("readiness#1"));
        attempt.report().usage(900, 50, 2, 1, 2300);
        attempt.report().context(new ContextSelection(List.of("e3"), 0.8, "the latest answer"), "fp");
        StepAttempt record = StepAttempt.succeeded(attempt, AgentId.READINESS, "ReadinessVerdict", "{\"status\":\"READY\"}");
        JsonMemoryCodec codec = JsonFixtures.codec();

        StepAttempt read = codec.decode(new MemoryEntry(new WorkId("w"), 1, MemoryId.ATTEMPTS,
                codec.typeOf(StepAttempt.class), codec.encode(record), Producer.agent("readiness"), Instant.EPOCH,
                false), StepAttempt.class);

        assertThat(read).isEqualTo(record);
        assertThat(read.tokens()).isEqualTo(950);
        assertThat(read.costUsd()).isEqualTo(0.0023);
        assertThat(read.report().costMicros()).isEqualTo(2300);
        assertThat(read.report().selection().ids()).containsExactly("e3");
        assertThat(read.report().fingerprint()).isEqualTo("fp");
        assertThat(read.failure()).isNull();
    }

    @Test
    void aFailureRebuildsItsClassAndItsTextStaysOutOfToString() {
        AttemptContext attempt = AttemptContext.first(new StepKey("readiness#1"));
        StepAttempt failed = StepAttempt.failed(attempt, AgentId.READINESS,
                new StepFailure.Semantic("output-truncated", "the reply hit max_tokens"));
        StepAttempt done = StepAttempt.succeeded(attempt, AgentId.READINESS, "String", "secret requirement text");

        assertThat(failed.failure()).isEqualTo(new StepFailure.Semantic("output-truncated", "the reply hit max_tokens"));
        assertThat(done.toString()).doesNotContain("secret");
        assertThatThrownBy(() -> new StepAttempt("s", "a", 1, StepAttempt.Result.SUCCEEDED, null, null, null, 0, 0, 0,
                0, 0.0, null, null, null, null, null, null, null, null)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void aRecordWrittenBeforeCostsExistedReadsAsCostingNothing() {
        AttemptContext attempt = AttemptContext.first(new StepKey("readiness#1"));
        StepAttempt record = StepAttempt.succeeded(attempt, AgentId.READINESS, "String", "\"READY\"");
        JsonMemoryCodec codec = JsonFixtures.codec();
        String payload = codec.encode(record);
        String older = payload.replaceFirst(",?\"costUsd\":[^,}]+", "");

        StepAttempt read = codec.decode(new MemoryEntry(new WorkId("w"), 1, MemoryId.ATTEMPTS,
                codec.typeOf(StepAttempt.class), older, Producer.agent("readiness"), Instant.EPOCH, false),
                StepAttempt.class);

        assertThat(older).as("the field is really gone").doesNotContain("costUsd");
        assertThat(read.costUsd()).isZero();
    }
}
