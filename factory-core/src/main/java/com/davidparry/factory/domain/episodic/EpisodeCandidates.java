package com.davidparry.factory.domain.episodic;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import com.davidparry.factory.domain.agent.AgentSpec;
import com.davidparry.factory.domain.agent.CandidateOffer;
import com.davidparry.factory.domain.agent.CandidateSource;
import com.davidparry.factory.domain.agent.CandidateTraits;
import com.davidparry.factory.domain.agent.ContextCandidate;
import com.davidparry.factory.domain.agent.EpisodesReference;
import com.davidparry.factory.domain.agent.MemoryQuery;
import com.davidparry.factory.domain.agent.OfferedCandidate;
import com.davidparry.factory.domain.memory.MemoryScope;
import com.davidparry.factory.domain.memory.ReadPriority;

/**
 * Offers an agent whose pack reads episodes what earlier steps like its own did: the episodes the
 * {@link RepresentativeSelector} picks, up to the pack's limit, from the newest {@link #POOL} of the
 * agent's partition, leaving out the work's own, which its board already holds. Each is advice under
 * the {@code episodes} heading, written under the contract version it names, and the offer is staged
 * when the block is.
 */
public final class EpisodeCandidates implements CandidateSource {

    public static final String SECTION = "episodes";

    /** Its candidates' ids start with this, which no board entry's or fact's does. */
    public static final String PREFIX = "h";

    /** How many of a partition's newest episodes the selector picks from. */
    static final int POOL = 50;

    private final EpisodeRepository episodes;

    private final MemoryScope scope;

    private final RepresentativeSelector selector;

    public EpisodeCandidates(EpisodeRepository episodes, MemoryScope scope, RepresentativeSelector selector) {
        this.episodes = Objects.requireNonNull(episodes, "episodes");
        this.scope = Objects.requireNonNull(scope, "scope");
        this.selector = Objects.requireNonNull(selector, "selector");
    }

    @Override
    public CandidateOffer offer(MemoryQuery query) {
        AgentSpec<?, ?> spec = query.spec();
        EpisodesReference reference = spec.episodes();
        if (reference == null) {
            return CandidateOffer.none();
        }
        List<Episode> pool = this.episodes.query(new EpisodeQuery(this.scope, spec.id(), spec.contract().version(),
                POOL)).stream().filter(episode -> !episode.work().equals(query.work())).toList();
        List<Episode> chosen = this.selector.select(pool, reference.limit(),
                episode -> query.estimator().estimate(text(episode)));
        List<OfferedCandidate> offered = new ArrayList<>();
        for (int position = 0; position < chosen.size(); position++) {
            Episode episode = chosen.get(position);
            String text = text(episode);
            offered.add(new OfferedCandidate(
                    new ContextCandidate(PREFIX + episode.id().substring(0, 12), SECTION, text, ReadPriority.OPTIONAL,
                            position, query.estimator().estimate(text) + 2),
                    new CandidateTraits(null, CandidateTraits.Lifecycle.CURRENT, CandidateTraits.Effect.RECOMMENDATION,
                            episode.contractVersion())));
        }
        return CandidateOffer.of(offered).withStaged(reference.staged());
    }

    /** What a prompt shows of {@code episode}: its step, how it ended, what it did, and its lesson. */
    static String text(Episode episode) {
        String told = episode.step().value() + " " + episode.outcome().code() + ": " + episode.summary();
        return episode.lesson() == null ? told : told + "\nLesson: " + episode.lesson();
    }
}
