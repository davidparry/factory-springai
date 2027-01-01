package com.davidparry.factory.domain.improvement;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;

import com.davidparry.factory.domain.agent.CandidateOffer;
import com.davidparry.factory.domain.agent.CandidateSource;
import com.davidparry.factory.domain.agent.CandidateTraits;
import com.davidparry.factory.domain.agent.ContextCandidate;
import com.davidparry.factory.domain.agent.MemoryQuery;
import com.davidparry.factory.domain.agent.OfferedCandidate;
import com.davidparry.factory.domain.memory.ReadPriority;
import com.davidparry.factory.domain.memory.WorkId;

/**
 * Offers the agents that plan and build the most urgent open findings of the application they work
 * on, and the framework findings about that same agent. At most {@link #LIMIT} are offered, and
 * none the screen refuses.
 */
public final class FindingCandidates implements CandidateSource {

    public static final String SECTION = "room-for-improvement";

    public static final int LIMIT = 5;

    private final FindingStore store;

    private final Set<String> agents;

    private final Function<WorkId, String> scopes;

    private final Predicate<String> allowed;

    public FindingCandidates(FindingStore store, Set<String> agents, Function<WorkId, String> scopes,
            Predicate<String> allowed) {
        this.store = store;
        this.agents = Set.copyOf(agents);
        this.scopes = scopes;
        this.allowed = allowed;
    }

    @Override
    public CandidateOffer offer(MemoryQuery query) {
        String agent = query.spec().id().value();
        if (!this.agents.contains(agent)) {
            return CandidateOffer.none();
        }
        String scope = this.scopes.apply(query.work());
        List<Finding> relevant = this.store.all().stream().filter(finding -> finding.status().active())
                .filter(finding -> finding.category() == Finding.Category.APPLICATION ? finding.scope().equals(scope)
                        : finding.area().equals(agent))
                .filter(finding -> this.allowed.test(finding.line())).limit(LIMIT).toList();
        List<OfferedCandidate> offered = new ArrayList<>();
        for (Finding finding : relevant) {
            String text = finding.line();
            offered.add(new OfferedCandidate(new ContextCandidate("f" + finding.id().substring(0, 8), SECTION, text,
                    ReadPriority.OPTIONAL, offered.size(), query.estimator().estimate(text) + 2),
                    CandidateTraits.board()));
        }
        return CandidateOffer.of(offered);
    }
}
