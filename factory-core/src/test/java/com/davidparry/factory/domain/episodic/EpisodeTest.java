package com.davidparry.factory.domain.episodic;

import java.time.Instant;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.MemoryScope;
import com.davidparry.factory.domain.memory.TextDigest;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.RunStatus;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

class EpisodeTest {

    private static final MemoryScope SCOPE = new MemoryScope("acme", "factory", "Billing", null);

    private static final AgentId AGENT = AgentId.READINESS;

    private static final WorkId WORK = new WorkId("work-1");

    private static final StepKey STEP = new StepKey("readiness#1");

    private static final Instant ENDED = Instant.parse("2026-12-01T10:00:00Z");

    /** Two recordings of one step's attempts under one contract are the same episode, whatever they say. */
    @Test
    void anEpisodesIdIsTheDigestOfItsWorkStepAttemptsAgentAndContract() {
        Episode episode = episode(WORK, 1, 2, 1, ENDED);
        Episode retold = new Episode(SCOPE.withRepository("/srv/billing"), AGENT, 1, WORK, STEP, 1, 2,
                EpisodeOutcome.FAILED, "fatal:refused", List.of(9L), "told again", "a lesson", List.of(),
                ENDED.plusSeconds(60));

        assertThat(episode.id()).isEqualTo(TextDigest.sha256("work-1|readiness#1|1-2|readiness|1"));
        assertThat(retold.id()).isEqualTo(episode.id());
        assertThat(Stream.of(episode(new WorkId("work-2"), 1, 2, 1, ENDED), episode(WORK, 2, 2, 1, ENDED),
                episode(WORK, 1, 3, 1, ENDED), episode(WORK, 1, 2, 2, ENDED)).map(Episode::id))
                .doesNotContain(episode.id()).doesNotHaveDuplicates();
    }

    @Test
    void itsTextIsStrippedAndCutToItsLimitBlankTextIsNoneAndItsEvidenceAscends() {
        Episode plain = new Episode(SCOPE, AGENT, 1, WORK, STEP, 1, 1, EpisodeOutcome.SUCCEEDED, "  ",
                List.of(5L, 3L, 5L), "  #1 succeeded  ", " ", null, ENDED);
        Episode wordy = new Episode(SCOPE, AGENT, 1, WORK, STEP, 1, 1, EpisodeOutcome.FAILED, "f".repeat(201),
                List.of(3L), "s".repeat(401), "l".repeat(Episode.LESSON_LIMIT),
                List.of(new ContextId("product:billing")), ENDED);

        assertThat(plain.failureClass()).isNull();
        assertThat(plain.summary()).isEqualTo("#1 succeeded");
        assertThat(plain.lesson()).isNull();
        assertThat(plain.evidence()).containsExactly(3L, 5L);
        assertThat(plain.contexts()).isEmpty();
        assertThat(wordy.failureClass()).hasSize(Episode.FAILURE_CLASS_LIMIT).endsWith("…");
        assertThat(wordy.summary()).hasSize(Episode.SUMMARY_LIMIT).endsWith("…");
        assertThat(wordy.lesson()).isEqualTo("l".repeat(Episode.LESSON_LIMIT));
        assertThat(wordy.contexts()).containsExactly(new ContextId("product:billing"));
    }

    @Test
    void anEpisodeNeedsAContractAnUpwardAttemptRangeBoardSequencesAndASummary() {
        assertThatIllegalArgumentException().isThrownBy(() -> new Episode(SCOPE, AGENT, 0, WORK, STEP, 1, 1,
                EpisodeOutcome.SUCCEEDED, null, List.of(), "#1 succeeded", null, null, ENDED))
                .withMessage("A contract version starts at 1, not 0");
        assertThatIllegalArgumentException().isThrownBy(() -> episode(WORK, 0, 1, 1, ENDED))
                .withMessage("An episode's attempts run upwards from 1, not from 0 to 1");
        assertThatIllegalArgumentException().isThrownBy(() -> episode(WORK, 2, 1, 1, ENDED))
                .withMessage("An episode's attempts run upwards from 1, not from 2 to 1");
        assertThatIllegalArgumentException().isThrownBy(() -> new Episode(SCOPE, AGENT, 1, WORK, STEP, 1, 1,
                EpisodeOutcome.SUCCEEDED, null, List.of(4L, 0L), "#1 succeeded", null, null, ENDED))
                .withMessage("Evidence is board sequences, which start at 1");
        assertThatIllegalArgumentException().isThrownBy(() -> new Episode(SCOPE, AGENT, 1, WORK, STEP, 1, 1,
                EpisodeOutcome.SUCCEEDED, null, List.of(), " ", null, null, ENDED))
                .withMessage("An episode needs a summary of what its step did");
    }

    @Test
    void anEpisodeNeedsItsScopeAgentWorkStepOutcomeEvidenceAndEnd() {
        assertThatNullPointerException().isThrownBy(() -> new Episode(null, AGENT, 1, WORK, STEP, 1, 1,
                EpisodeOutcome.SUCCEEDED, null, List.of(), "s", null, null, ENDED)).withMessage("scope");
        assertThatNullPointerException().isThrownBy(() -> new Episode(SCOPE, null, 1, WORK, STEP, 1, 1,
                EpisodeOutcome.SUCCEEDED, null, List.of(), "s", null, null, ENDED)).withMessage("agent");
        assertThatNullPointerException().isThrownBy(() -> new Episode(SCOPE, AGENT, 1, null, STEP, 1, 1,
                EpisodeOutcome.SUCCEEDED, null, List.of(), "s", null, null, ENDED)).withMessage("work");
        assertThatNullPointerException().isThrownBy(() -> new Episode(SCOPE, AGENT, 1, WORK, null, 1, 1,
                EpisodeOutcome.SUCCEEDED, null, List.of(), "s", null, null, ENDED)).withMessage("step");
        assertThatNullPointerException().isThrownBy(() -> new Episode(SCOPE, AGENT, 1, WORK, STEP, 1, 1, null,
                null, List.of(), "s", null, null, ENDED)).withMessage("outcome");
        assertThatNullPointerException().isThrownBy(() -> new Episode(SCOPE, AGENT, 1, WORK, STEP, 1, 1,
                EpisodeOutcome.SUCCEEDED, null, null, "s", null, null, ENDED)).withMessage("evidence");
        assertThatNullPointerException().isThrownBy(() -> new Episode(SCOPE, AGENT, 1, WORK, STEP, 1, 1,
                EpisodeOutcome.SUCCEEDED, null, List.of(), "s", null, null, null)).withMessage("endedAt");
    }

    @Test
    void theNewestEpisodeComesFirstAndEpisodesThatEndedTogetherGoById() {
        Episode oldest = episode(WORK, 1, 1, 1, ENDED);
        Episode tied = episode(new WorkId("work-2"), 1, 1, 1, ENDED.plusSeconds(60));
        Episode alsoTied = episode(new WorkId("work-3"), 1, 1, 1, ENDED.plusSeconds(60));
        Episode first = tied.id().compareTo(alsoTied.id()) < 0 ? tied : alsoTied;
        Episode second = first == tied ? alsoTied : tied;

        assertThat(Stream.of(oldest, tied, alsoTied).sorted(Episode.NEWEST_FIRST))
                .containsExactly(first, second, oldest);
    }

    @Test
    void aQueryMatchesItsTenantFactoryProjectAgentAndContractWhateverRepositoryARunRead() {
        EpisodeQuery query = new EpisodeQuery(SCOPE, AGENT, 1, 5);

        assertThat(query.matches(episode(WORK, 1, 1, 1, ENDED))).isTrue();
        assertThat(query.matches(new Episode(SCOPE.withRepository("/srv/billing"), AGENT, 1, WORK, STEP, 1, 1,
                EpisodeOutcome.SUCCEEDED, null, List.of(), "s", null, null, ENDED))).isTrue();
        assertThat(query.matches(new Episode(new MemoryScope("acme", "factory", "Search", null), AGENT, 1, WORK,
                STEP, 1, 1, EpisodeOutcome.SUCCEEDED, null, List.of(), "s", null, null, ENDED))).isFalse();
        assertThat(query.matches(new Episode(SCOPE, AgentId.TRACEABILITY, 1, WORK, STEP, 1, 1,
                EpisodeOutcome.SUCCEEDED, null, List.of(), "s", null, null, ENDED))).isFalse();
        assertThat(query.matches(episode(WORK, 1, 1, 2, ENDED))).isFalse();
    }

    @Test
    void aQueryNeedsItsPartitionAndReadsAtLeastOneEpisode() {
        assertThatIllegalArgumentException().isThrownBy(() -> new EpisodeQuery(SCOPE, AGENT, 0, 5))
                .withMessage("A contract version starts at 1, not 0");
        assertThatIllegalArgumentException().isThrownBy(() -> new EpisodeQuery(SCOPE, AGENT, 1, 0))
                .withMessage("A query reads at least one episode, not 0");
        assertThatNullPointerException().isThrownBy(() -> new EpisodeQuery(null, AGENT, 1, 5)).withMessage("scope");
        assertThatNullPointerException().isThrownBy(() -> new EpisodeQuery(SCOPE, null, 1, 5)).withMessage("agent");
    }

    /** A run that failed, escalated or was stopped did so at a step; any other end resolves no step. */
    @Test
    void theRunsEndSaysHowTheStepItEndedAtEnded() {
        assertThat(EpisodeOutcome.endedAt(RunStatus.FAILED)).isEqualTo(EpisodeOutcome.FAILED);
        assertThat(EpisodeOutcome.endedAt(RunStatus.ESCALATED)).isEqualTo(EpisodeOutcome.ESCALATED);
        assertThat(EpisodeOutcome.endedAt(RunStatus.TERMINATED)).isEqualTo(EpisodeOutcome.TERMINATED);
        assertThat(EpisodeOutcome.endedAt(RunStatus.COMPLETED)).isEqualTo(EpisodeOutcome.UNRESOLVED);
        assertThat(EpisodeOutcome.ESCALATED.code()).isEqualTo("escalated");
    }

    private static Episode episode(WorkId work, int first, int last, int contractVersion, Instant ended) {
        return new Episode(SCOPE, AGENT, contractVersion, work, STEP, first, last, EpisodeOutcome.SUCCEEDED, null,
                List.of(2L), "#1 succeeded", null, List.of(), ended);
    }
}
