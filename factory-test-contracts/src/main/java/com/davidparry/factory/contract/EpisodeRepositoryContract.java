package com.davidparry.factory.contract;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.episodic.Episode;
import com.davidparry.factory.domain.episodic.EpisodeOutcome;
import com.davidparry.factory.domain.episodic.EpisodeQuery;
import com.davidparry.factory.domain.episodic.EpisodeRepository;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.MemoryScope;
import com.davidparry.factory.domain.memory.WorkId;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * What every {@link EpisodeRepository} adapter must do: keep an episode once under its id, the first
 * recording winning; give it back as it was recorded; and answer a query from its own partition, a
 * tenant, factory, project, agent and contract version, whatever repository each run read, newest
 * first and by id among episodes that ended together, up to the query's limit. Each backend's test
 * extends this class and supplies an empty repository through {@link #newRepository}.
 */
public abstract class EpisodeRepositoryContract {

    protected static final MemoryScope SCOPE = new MemoryScope("acme", "factory", "Billing", null);

    protected static final AgentId AGENT = AgentId.READINESS;

    protected static final Instant ENDED = Instant.parse("2026-12-01T10:00:00Z");

    private EpisodeRepository repository;

    /** A repository that holds no episodes. */
    protected abstract EpisodeRepository newRepository();

    @BeforeEach
    void setUp() {
        this.repository = newRepository();
    }

    @Test
    void anEpisodeIsKeptOnceAndTheFirstRecordingWins() {
        Episode first = episode(SCOPE, AGENT, 1, "work-1", ENDED);
        Episode again = new Episode(SCOPE, AGENT, 1, first.work(), first.step(), 1, 1, EpisodeOutcome.FAILED,
                "fatal:refused", List.of(7L), "recorded by a second job", "a later lesson", List.of(),
                ENDED.plusSeconds(60));

        assertThat(again.id()).isEqualTo(first.id());
        assertThat(this.repository.record(first)).isTrue();
        assertThat(this.repository.record(again)).isFalse();
        assertThat(this.repository.query(query(10))).containsExactly(first);
    }

    @Test
    void anEpisodeComesBackAsItWasRecorded() {
        Episode full = new Episode(SCOPE.withRepository("https://git.example.com/acme/billing.git"), AGENT, 2,
                new WorkId("work-1"), new StepKey("readiness#2"), 1, 3, EpisodeOutcome.ESCALATED,
                "semantic:invalid-output", List.of(4L, 9L, 12L),
                "#1 transient:rate-limited, #2 semantic:invalid-output, #3 semantic:invalid-output on claude-sonnet",
                "Name the currency before the amount.", List.of(new ContextId("product:billing"),
                        new ContextId("product:search")), ENDED);
        Episode bare = new Episode(SCOPE, AGENT, 2, new WorkId("work-2"), new StepKey("readiness#1"), 1, 1,
                EpisodeOutcome.SUCCEEDED, null, List.of(3L), "#1 succeeded", null, List.of(), ENDED.minusSeconds(60));

        record(full, bare);

        assertThat(this.repository.query(new EpisodeQuery(SCOPE, AGENT, 2, 10))).containsExactly(full, bare);
    }

    @Test
    void aQueryReadsOnlyItsOwnPartitionWhateverRepositoryARunRead() {
        Episode own = episode(SCOPE, AGENT, 1, "own", ENDED);
        Episode otherRepository = episode(SCOPE.withRepository("/srv/billing"), AGENT, 1, "other-repository",
                ENDED.minusSeconds(1));
        record(own, otherRepository,
                episode(new MemoryScope("globex", "factory", "Billing", null), AGENT, 1, "other-tenant", ENDED),
                episode(new MemoryScope("acme", "second", "Billing", null), AGENT, 1, "other-factory", ENDED),
                episode(new MemoryScope("acme", "factory", "Search", null), AGENT, 1, "other-project", ENDED),
                episode(SCOPE, AgentId.TRACEABILITY, 1, "other-agent", ENDED),
                episode(SCOPE, AGENT, 2, "other-contract", ENDED));

        assertThat(this.repository.query(query(10))).containsExactly(own, otherRepository);
        assertThat(this.repository.query(new EpisodeQuery(SCOPE, AGENT, 3, 10)))
                .as("a partition nothing was recorded in").isEmpty();
    }

    @Test
    void aQueryIsNewestFirstThenByIdAmongEpisodesThatEndedTogetherUpToItsLimit() {
        Episode oldest = episode(SCOPE, AGENT, 1, "work-1", ENDED);
        Episode tied = episode(SCOPE, AGENT, 1, "work-2", ENDED.plusSeconds(3600));
        Episode alsoTied = episode(SCOPE, AGENT, 1, "work-3", ENDED.plusSeconds(3600));
        record(oldest, tied, alsoTied);
        List<Episode> byId = Stream.of(tied, alsoTied).sorted(Comparator.comparing(Episode::id)).toList();

        assertThat(this.repository.query(query(10))).containsExactly(byId.get(0), byId.get(1), oldest);
        assertThat(this.repository.query(query(2))).containsExactly(byId.get(0), byId.get(1));
        assertThat(this.repository.query(query(1))).containsExactly(byId.get(0));
    }

    private void record(Episode... episodes) {
        for (Episode episode : episodes) {
            this.repository.record(episode);
        }
    }

    private static EpisodeQuery query(int limit) {
        return new EpisodeQuery(SCOPE, AGENT, 1, limit);
    }

    private static Episode episode(MemoryScope scope, AgentId agent, int contractVersion, String work, Instant ended) {
        return new Episode(scope, agent, contractVersion, new WorkId(work), new StepKey(agent.value() + "#1"), 1, 1,
                EpisodeOutcome.SUCCEEDED, null, List.of(2L), "#1 succeeded", null,
                List.of(new ContextId("product:billing")), ended);
    }
}
