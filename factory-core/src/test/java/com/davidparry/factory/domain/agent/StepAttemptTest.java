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
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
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
                0, 0.0, null, null, null, null, null, null, null, null, null, null, null))
                .isInstanceOf(IllegalArgumentException.class);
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

    @Test
    void anAttemptIsNumberedFromOneAndCarriesWhatItsResultNeeds() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> record(0, StepAttempt.Result.SUCCEEDED, null, null, null, null, "x"))
                .withMessage("Attempts are numbered from 1, not 0");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> record(1, StepAttempt.Result.FAILED, null, "refused", null, null, null))
                .withMessage("A failed attempt needs its failure");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> record(1, StepAttempt.Result.FAILED, "fatal", null, null, null, null))
                .withMessage("A failed attempt needs its failure");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> record(1, StepAttempt.Result.SUCCEEDED, null, null, null, null, null))
                .withMessage("A successful attempt needs its output");
    }

    @Test
    void aRecordWithoutAChoiceOrRoutingHasNoneAndAChoiceWithoutConfidenceIsNotReused() {
        StepAttempt bare = record(1, StepAttempt.Result.SUCCEEDED, null, null, null, null, "x");
        StepAttempt unsure = record(1, StepAttempt.Result.SUCCEEDED, null, null, List.of("e3"), null, "x");

        assertThat(bare.selectedIds()).isEmpty();
        assertThat(bare.routing()).isEmpty();
        assertThat(unsure.report().selection()).isNull();
    }

    /**
     * Either result keeps the digest, profile revision and session generation of its latest call's
     * memory pack, and its entries carry the pack's manifest after the record, in the memory-packs
     * slice; a record whose attempt never planned a call has neither.
     */
    @Test
    void anAttemptNamesTheMemoryPackItsLatestCallWasGivenAndCarriesItsManifest() {
        AttemptContext attempt = AttemptContext.first(new StepKey("readiness#1"));
        MemoryPackManifest pack = MemoryPackManifest.of(4, 3, "revision", List.of("e2"), List.of(), 500, 20);
        JsonMemoryCodec codec = JsonFixtures.codec();
        StepAttempt unplanned = StepAttempt.succeeded(attempt, AgentId.READINESS, "String", "\"READY\"");
        attempt.report().pack(pack);

        StepAttempt done = StepAttempt.succeeded(attempt, AgentId.READINESS, "String", "\"READY\"");
        StepAttempt failed = StepAttempt.failed(attempt, AgentId.READINESS,
                new StepFailure.Semantic("schema-invalid", "no id"));

        for (StepAttempt record : List.of(done, failed)) {
            assertThat(record.packDigest()).isEqualTo(pack.digest());
            assertThat(record.profileRevision()).isEqualTo("revision");
            assertThat(record.sessionGeneration()).isEqualTo(3);
            assertThat(record.entries(codec, pack)).extracting(entry -> entry.slice())
                    .containsExactly(MemoryId.ATTEMPTS, MemoryId.MEMORY_PACKS);
        }
        assertThat(codec.decode(new MemoryEntry(new WorkId("w"), 2, MemoryId.MEMORY_PACKS,
                codec.typeOf(MemoryPackManifest.class), done.entries(codec, pack).get(1).payload(),
                Producer.agent("readiness"), Instant.EPOCH, false), MemoryPackManifest.class)).isEqualTo(pack);
        assertThat(unplanned.packDigest()).isNull();
        assertThat(unplanned.profileRevision()).isNull();
        assertThat(unplanned.sessionGeneration()).isNull();
        assertThat(StepAttempt.failed(AttemptContext.first(new StepKey("readiness#1")), AgentId.READINESS,
                new StepFailure.Semantic("schema-invalid", "no id")).packDigest()).isNull();
        assertThat(unplanned.entries(codec, null)).extracting(entry -> entry.slice())
                .containsExactly(MemoryId.ATTEMPTS);
    }

    @Test
    void aFailedAttemptKeepsTheChoiceItMadeAndNamesItsFailure() {
        AttemptContext attempt = AttemptContext.first(new StepKey("readiness#1"));
        attempt.report().context(new ContextSelection(List.of("e3"), 0.8, "the latest answer"), "fp");

        StepAttempt failed = StepAttempt.failed(attempt, AgentId.READINESS,
                new StepFailure.Semantic("schema-invalid", "no id"));

        assertThat(failed.selectedIds()).containsExactly("e3");
        assertThat(failed.selectionConfidence()).isEqualTo(0.8);
        assertThat(failed.selectionReason()).isEqualTo("the latest answer");
        assertThat(failed.report().selection().ids()).containsExactly("e3");
        assertThat(failed.toString()).contains("failure=semantic:schema-invalid").contains("selected=[e3]");
    }

    private static StepAttempt record(int number, StepAttempt.Result result, String failureKind, String reason,
            List<String> selected, Double confidence, String output) {
        return new StepAttempt("readiness#1", "readiness", number, result, failureKind, reason, null, 0, 0, 0, 0, 0.0,
                selected, confidence, null, null, "String", output, null, null, null, null, null);
    }
}
