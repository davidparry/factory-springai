package com.davidparry.factory.domain.episodic;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.function.ToIntFunction;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.memory.MemoryScope;
import com.davidparry.factory.domain.memory.WorkId;

import static com.davidparry.factory.domain.episodic.EpisodeOutcome.ESCALATED;
import static com.davidparry.factory.domain.episodic.EpisodeOutcome.FAILED;
import static com.davidparry.factory.domain.episodic.EpisodeOutcome.SUCCEEDED;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

class RepresentativeSelectorTest {

    private static final Instant NOW = Instant.parse("2026-12-16T12:00:00Z");

    private static final String INVALID = "semantic:invalid-output";

    /** An episode costs its summary's length, so each test sets what each one costs. */
    private static final ToIntFunction<Episode> TOKENS = episode -> episode.summary().length();

    private final RepresentativeSelector selector = new RepresentativeSelector();

    /**
     * The newest three are one situation three times; the selection shows three: the rarest failure,
     * the success against a failing trend, and the newest of the common failure.
     */
    @Test
    void theSelectionShowsMoreSituationsThanTheNewestWould() {
        Episode first = episode(1, FAILED, INVALID, 10);
        Episode success = episode(4, SUCCEEDED, null, 10);
        Episode refused = episode(5, ESCALATED, "fatal:refused", 10);
        List<Episode> pool = List.of(first, episode(2, FAILED, INVALID, 10), episode(3, FAILED, INVALID, 10), success,
                refused, episode(6, FAILED, "transient:timeout", 10));

        List<Episode> selected = this.selector.select(pool, 3, TOKENS);

        assertThat(selected).containsExactly(first, success, refused);
        assertThat(situations(selected)).hasSize(3);
        assertThat(situations(pool.subList(0, 3))).hasSize(1);
    }

    @Test
    void withRoomForTwoTheRarestFailureAndTheSuccessAgainstTheTrendTakeBoth() {
        Episode success = episode(3, SUCCEEDED, null, 10);
        Episode refused = episode(4, ESCALATED, "fatal:refused", 10);
        List<Episode> pool = List.of(episode(1, FAILED, INVALID, 10), episode(2, FAILED, INVALID, 10), success,
                refused, episode(5, FAILED, INVALID, 10));

        assertThat(this.selector.select(pool, 2, TOKENS)).containsExactly(success, refused);
    }

    /** No success is kept back while successes are not outnumbered, nor when there is none. */
    @Test
    void aSuccessIsKeptBackOnlyWhenFailuresOutnumberSuccesses() {
        Episode newest = episode(1, SUCCEEDED, null, 10);
        Episode rare = episode(3, FAILED, INVALID, 10);
        List<Episode> even = List.of(newest, episode(2, SUCCEEDED, null, 10), rare, episode(4, SUCCEEDED, null, 10),
                episode(5, FAILED, "transient:timeout", 10));
        Episode common = episode(1, FAILED, INVALID, 10);
        Episode timeout = episode(3, FAILED, "transient:timeout", 10);
        List<Episode> failing = List.of(common, episode(2, FAILED, INVALID, 10), timeout);

        assertThat(this.selector.select(even, 2, TOKENS)).containsExactly(newest, rare);
        assertThat(this.selector.select(failing, 2, TOKENS)).containsExactly(common, timeout);
    }

    @Test
    void amongSituationsNotShownTheCheapestGoesFirstAndATieGoesToTheNewer() {
        Episode cheap = episode(2, FAILED, "transient:timeout", 10);
        List<Episode> pool = List.of(episode(1, FAILED, INVALID, 30), cheap, episode(3, FAILED, "fatal:refused", 10));

        assertThat(this.selector.select(pool, 1, TOKENS)).containsExactly(cheap);
    }

    /** Once each situation is shown the newest of the rest fill the limit, so one situation gets a top-k. */
    @Test
    void aPoolOfOneSituationGetsTheNewestAsATopKWould() {
        List<Episode> pool = List.of(episode(1, SUCCEEDED, null, 10), episode(2, SUCCEEDED, null, 5),
                episode(3, SUCCEEDED, null, 10), episode(4, SUCCEEDED, null, 10), episode(5, SUCCEEDED, null, 10));

        assertThat(this.selector.select(pool, 3, TOKENS)).containsExactlyElementsOf(pool.subList(0, 3));
    }

    @Test
    void aPoolTheLimitHoldsIsShownWhole() {
        List<Episode> pool = List.of(episode(1, FAILED, INVALID, 10), episode(2, SUCCEEDED, null, 10));

        assertThat(this.selector.select(pool, 2, TOKENS)).containsExactlyElementsOf(pool);
        assertThat(this.selector.select(List.of(), 3, TOKENS)).isEmpty();
    }

    @Test
    void aSelectionHoldsAtLeastOneEpisodeAndKnowsWhatEachCosts() {
        List<Episode> pool = List.of(episode(1, SUCCEEDED, null, 10));

        assertThatIllegalArgumentException().isThrownBy(() -> this.selector.select(pool, 0, TOKENS))
                .withMessage("A selection holds at least one episode, not 0");
        assertThatNullPointerException().isThrownBy(() -> this.selector.select(pool, 1, null)).withMessage("tokens");
    }

    @Test
    void aSituationIsAnOutcomeWithTheFailureBehindIt() {
        assertThat(RepresentativeSelector.situation(episode(1, FAILED, INVALID, 10)))
                .isEqualTo("FAILED semantic:invalid-output");
        assertThat(RepresentativeSelector.situation(episode(1, SUCCEEDED, null, 10))).isEqualTo("SUCCEEDED ");
    }

    private static Set<String> situations(List<Episode> episodes) {
        return episodes.stream().map(RepresentativeSelector::situation).collect(Collectors.toSet());
    }

    /** The {@code age}th newest episode, whose summary costs {@code cost} tokens. */
    private static Episode episode(int age, EpisodeOutcome outcome, String failureClass, int cost) {
        return new Episode(new MemoryScope("acme", "factory", "Billing", null), AgentId.READINESS, 1,
                new WorkId("work-" + age), new StepKey("readiness#1"), 1, 1, outcome, failureClass, List.of(),
                "s".repeat(cost), null, List.of(), NOW.minusSeconds(age));
    }
}
