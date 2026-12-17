package com.davidparry.factory.domain.episodic;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.ToIntFunction;
import java.util.stream.IntStream;

/**
 * Picks the episodes a prompt is shown from a partition's newest. The newest k are often k of the
 * same thing; this shows as many different situations as the limit holds, a situation being an
 * outcome with the failure behind it. Among episodes of situations not shown yet, the one that costs
 * the fewest tokens goes first, so the tokens spent cover the most situations.
 *
 * <p>With room for two or more, two places are kept back first: the newest episode of the rarest
 * failure, and, when failures outnumber successes, the newest success, the counterexample to the
 * trend. Ties go to the newer episode, and once every situation is shown the newest of the rest fill
 * the limit, so a pool of one situation gets the newest k, as a plain top-k would.
 */
public final class RepresentativeSelector {

    /**
     * @param newestFirst the candidates, newest first, as {@link EpisodeRepository#query} returns them
     * @param limit how many the prompt may show
     * @param tokens what each episode costs in the prompt
     * @return at most {@code limit} of them, newest first
     */
    public List<Episode> select(List<Episode> newestFirst, int limit, ToIntFunction<Episode> tokens) {
        if (limit < 1) {
            throw new IllegalArgumentException("A selection holds at least one episode, not " + limit);
        }
        Objects.requireNonNull(tokens, "tokens");
        List<Episode> pool = List.copyOf(newestFirst);
        if (pool.size() <= limit) {
            return pool;
        }
        boolean[] chosen = new boolean[pool.size()];
        Set<String> shown = new HashSet<>();
        int count = 0;
        if (limit > 1) {
            count += keep(pool, rarestFailure(pool), chosen, shown);
            count += keep(pool, counterexample(pool), chosen, shown);
        }
        while (count < limit) {
            int cheapest = cheapestUnshown(pool, chosen, shown, tokens);
            if (cheapest < 0) {
                break;
            }
            count += keep(pool, cheapest, chosen, shown);
        }
        for (int i = 0; count < limit; i++) {
            if (!chosen[i]) {
                chosen[i] = true;
                count++;
            }
        }
        List<Episode> picked = new ArrayList<>();
        for (int i = 0; i < pool.size(); i++) {
            if (chosen[i]) {
                picked.add(pool.get(i));
            }
        }
        return picked;
    }

    /** An outcome with the failure behind it, such as {@code FAILED semantic:invalid-output}. */
    static String situation(Episode episode) {
        return episode.outcome() + " " + Objects.toString(episode.failureClass(), "");
    }

    /** One more episode chosen, unless {@code index} names none. */
    private static int keep(List<Episode> pool, int index, boolean[] chosen, Set<String> shown) {
        if (index < 0) {
            return 0;
        }
        chosen[index] = true;
        shown.add(situation(pool.get(index)));
        return 1;
    }

    /** The newest episode of the situation that ended in no success least often, or -1 when every one succeeded. */
    private static int rarestFailure(List<Episode> pool) {
        Map<String, Integer> counts = new HashMap<>();
        pool.forEach(episode -> counts.merge(situation(episode), 1, Integer::sum));
        int rarest = -1;
        for (int i = 0; i < pool.size(); i++) {
            Episode episode = pool.get(i);
            if (episode.outcome() != EpisodeOutcome.SUCCEEDED
                    && (rarest < 0 || counts.get(situation(episode)) < counts.get(situation(pool.get(rarest))))) {
                rarest = i;
            }
        }
        return rarest;
    }

    /** The newest success when failures outnumber successes, or -1 when they do not or none succeeded. */
    private static int counterexample(List<Episode> pool) {
        long successes = pool.stream().filter(RepresentativeSelector::succeeded).count();
        if (successes == 0 || successes * 2 >= pool.size()) {
            return -1;
        }
        return IntStream.range(0, pool.size()).filter(i -> succeeded(pool.get(i))).findFirst().orElse(-1);
    }

    /** The cheapest episode not chosen of a situation not shown, the newer on a tie; -1 when none is left. */
    private static int cheapestUnshown(List<Episode> pool, boolean[] chosen, Set<String> shown,
            ToIntFunction<Episode> tokens) {
        int cheapest = -1;
        int cost = 0;
        for (int i = 0; i < pool.size(); i++) {
            Episode episode = pool.get(i);
            if (!chosen[i] && !shown.contains(situation(episode))) {
                int its = tokens.applyAsInt(episode);
                if (cheapest < 0 || its < cost) {
                    cheapest = i;
                    cost = its;
                }
            }
        }
        return cheapest;
    }

    private static boolean succeeded(Episode episode) {
        return episode.outcome() == EpisodeOutcome.SUCCEEDED;
    }
}
