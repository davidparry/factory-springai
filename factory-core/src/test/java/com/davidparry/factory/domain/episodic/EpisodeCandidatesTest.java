package com.davidparry.factory.domain.episodic;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.memory.InMemoryEpisodeRepository;
import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.domain.agent.AgentContract;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentSpec;
import com.davidparry.factory.domain.agent.CandidateOffer;
import com.davidparry.factory.domain.agent.CandidateTraits;
import com.davidparry.factory.domain.agent.CandidateTraits.Effect;
import com.davidparry.factory.domain.agent.CandidateTraits.Lifecycle;
import com.davidparry.factory.domain.agent.ContextCandidate;
import com.davidparry.factory.domain.agent.EligibilityPolicy;
import com.davidparry.factory.domain.agent.EpisodesReference;
import com.davidparry.factory.domain.agent.MemoryQuery;
import com.davidparry.factory.domain.agent.ModelRole;
import com.davidparry.factory.domain.agent.OfferedCandidate;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.memory.MemoryScope;
import com.davidparry.factory.domain.memory.ReadPriority;
import com.davidparry.factory.domain.memory.SessionView;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.testsupport.JsonFixtures;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

class EpisodeCandidatesTest {

    private static final MemoryScope SCOPE = new MemoryScope("acme", "factory", "Billing", null);

    private static final AgentId PROBE = new AgentId("probe");

    private static final WorkId WORK = new WorkId("w");

    private static final Instant NOW = Instant.parse("2026-12-16T12:00:00Z");

    private final InMemoryEpisodeRepository episodes = new InMemoryEpisodeRepository();

    private final EpisodeCandidates candidates = new EpisodeCandidates(this.episodes, SCOPE,
            new RepresentativeSelector());

    @Test
    void anAgentWhosePackReadsNoEpisodesIsOfferedNone() {
        this.episodes.record(episode("work-a", 2, EpisodeOutcome.SUCCEEDED, null, null, 60));

        assertThat(this.candidates.offer(query(probe().contract(new AgentContract(2, null)).build())))
                .isEqualTo(CandidateOffer.none());
    }

    /**
     * The work's own episode is on its board already, and an episode written under another contract
     * version is not the agent's; of the rest the selector picks the limit, a failing trend and the
     * success against it.
     */
    @Test
    void theSelectedEpisodesOfTheAgentsPartitionAreOfferedAsAdviceWithoutTheWorksOwn() {
        Episode failed = episode("work-a", 2, EpisodeOutcome.FAILED, "semantic:invalid-output",
                "Name the currency before the amount.", 60);
        Episode succeeded = episode("work-b", 2, EpisodeOutcome.SUCCEEDED, null, null, 120);
        for (Episode episode : List.of(episode(WORK.value(), 2, EpisodeOutcome.SUCCEEDED, null, null, 10), failed,
                succeeded, episode("work-c", 2, EpisodeOutcome.FAILED, "semantic:invalid-output", null, 180),
                episode("work-d", 1, EpisodeOutcome.SUCCEEDED, null, null, 30))) {
            this.episodes.record(episode);
        }
        MemoryQuery query = query(probe().episodes(new EpisodesReference(2)).contract(new AgentContract(2, null))
                .build());

        CandidateOffer offer = this.candidates.offer(query);

        assertThat(offer.generation()).isZero();
        assertThat(offer.candidates()).extracting(OfferedCandidate::candidate).containsExactly(
                candidate(failed, 0), candidate(succeeded, 1));
        assertThat(offer.candidates()).extracting(OfferedCandidate::traits)
                .containsOnly(new CandidateTraits(null, Lifecycle.CURRENT, Effect.RECOMMENDATION, 2));
        assertThat(offer.candidates()).extracting(OfferedCandidate::traits)
                .allSatisfy(traits -> assertThat(new EligibilityPolicy().refusal(query, traits)).isEmpty());
    }

    /** With room for one and no failure kept back, the episode whose text costs the prompt less goes. */
    @Test
    void anEpisodeCostsWhatItsTextCostsThePrompt() {
        Episode wordy = episode("work-a", 1, EpisodeOutcome.FAILED, "semantic:invalid-output",
                "Name the currency before the amount, in every criterion that states one.", 60);
        Episode terse = episode("work-b", 1, EpisodeOutcome.ESCALATED, "fatal:refused", null, 120);
        this.episodes.record(wordy);
        this.episodes.record(terse);

        CandidateOffer offer = this.candidates.offer(query(probe().episodes(new EpisodesReference(1)).build()));

        assertThat(offer.candidates()).extracting(offered -> offered.candidate().id())
                .containsExactly(EpisodeCandidates.PREFIX + terse.id().substring(0, 12));
        assertThat(offer.staged()).isFalse();
    }

    /** A staged block's episodes are offered as staged, for the composer to hold back. */
    @Test
    void aStagedBlocksEpisodesAreOfferedAsStaged() {
        Episode earlier = episode("work-a", 1, EpisodeOutcome.SUCCEEDED, null, null, 60);
        this.episodes.record(earlier);

        CandidateOffer offer = this.candidates.offer(query(probe().episodes(new EpisodesReference(2, true)).build()));

        assertThat(offer.staged()).isTrue();
        assertThat(offer.candidates()).extracting(OfferedCandidate::candidate).containsExactly(candidate(earlier, 0));
    }

    @Test
    void anEpisodeShowsItsStepHowItEndedWhatItDidAndItsLesson() {
        assertThat(EpisodeCandidates.text(episode("work-a", 1, EpisodeOutcome.SUCCEEDED, null, null, 60)))
                .isEqualTo("probe#1 succeeded: #1 succeeded");
        assertThat(EpisodeCandidates.text(episode("work-a", 1, EpisodeOutcome.ESCALATED, "fatal:refused",
                "Ask billing first.", 60))).isEqualTo("probe#1 escalated: #1 fatal:refused\nLesson: Ask billing first.");
    }

    @Test
    void candidatesNeedTheirRepositoryScopeAndSelector() {
        RepresentativeSelector selector = new RepresentativeSelector();

        assertThatNullPointerException().isThrownBy(() -> new EpisodeCandidates(null, SCOPE, selector))
                .withMessage("episodes");
        assertThatNullPointerException().isThrownBy(() -> new EpisodeCandidates(this.episodes, null, selector))
                .withMessage("scope");
        assertThatNullPointerException().isThrownBy(() -> new EpisodeCandidates(this.episodes, SCOPE, null))
                .withMessage("selector");
    }

    private static ContextCandidate candidate(Episode episode, int position) {
        String text = EpisodeCandidates.text(episode);
        return new ContextCandidate("h" + episode.id().substring(0, 12), "episodes", text, ReadPriority.OPTIONAL,
                position, text.length() + 2);
    }

    private static Episode episode(String work, int contractVersion, EpisodeOutcome outcome, String failureClass,
            String lesson, int secondsAgo) {
        return new Episode(SCOPE, PROBE, contractVersion, new WorkId(work), new StepKey("probe#1"), 1, 1, outcome,
                failureClass, List.of(1L), "#1 " + (failureClass == null ? "succeeded" : failureClass), lesson,
                List.of(), NOW.minusSeconds(secondsAgo));
    }

    private static AgentSpec.Builder<String, String> probe() {
        return AgentSpec.of(PROBE, String.class, String.class)
                .modelRole(ModelRole.DECISION)
                .systemPrompt("You weigh memory.")
                .userMessage(input -> input);
    }

    private static MemoryQuery query(AgentSpec<?, ?> spec) {
        return new MemoryQuery(spec, "task", WORK, 0, List.of(),
                new SessionView(new InMemoryMemoryStore(Clock.systemUTC()), JsonFixtures.codec()), String::length);
    }
}
