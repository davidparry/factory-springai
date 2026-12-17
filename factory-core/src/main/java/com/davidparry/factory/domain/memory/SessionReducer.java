package com.davidparry.factory.domain.memory;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.davidparry.factory.domain.model.TokenEstimator;

/**
 * Reduces an advisory slice to a {@link SessionProjection} without a model. The newest answer to a
 * question settles it and replaces the older answers to it, a question asked with no answer stays
 * open until an answer follows, and an earlier compactor's summary is kept as it is. Nothing is cut
 * to make the projection shorter: every answer still current is in it, word for word, by sequence.
 * The narrative names the replaced answers, within the token bound it is given.
 */
public final class SessionReducer {

    /** The version of this reduction, recorded in each projection it builds. */
    public static final int ALGORITHM = 1;

    /** How a narrative opens, before the replaced answers it names. */
    public static final String NARRATIVE_HEADING = "Answers replaced by a newer answer to the same question:";

    private final TokenEstimator estimator;

    private final int narrativeTokens;

    public SessionReducer(TokenEstimator estimator, int narrativeTokens) {
        this.estimator = Objects.requireNonNull(estimator, "estimator");
        if (narrativeTokens < 1) {
            throw new IllegalArgumentException("A narrative needs at least one token, not " + narrativeTokens);
        }
        this.narrativeTokens = narrativeTokens;
    }

    /**
     * The projection of {@code entries}, the slice's visible entries at {@code watermark}, oldest
     * first; empty when no answer was replaced, since a prompt would then show every entry anyway.
     */
    public Optional<SessionProjection> reduce(MemoryId slice, long watermark, List<MemoryEntry> entries) {
        Objects.requireNonNull(slice, "slice");
        Map<String, List<MemoryEntry>> answers = new LinkedHashMap<>();
        Map<String, MemoryEntry> open = new LinkedHashMap<>();
        List<Long> kept = new ArrayList<>();
        for (MemoryEntry entry : entries) {
            if (!entry.slice().equals(slice) || entry.hidden() || entry.sequence() > watermark) {
                throw new IllegalArgumentException("Entry %d is not a visible %s entry at head %d"
                        .formatted(entry.sequence(), slice, watermark));
            }
            if (BoardCompactor.SUMMARY_TYPE.equals(entry.type())) {
                kept.add(entry.sequence());
                continue;
            }
            String subject = Questions.subjectOf(entry.payload());
            if (Questions.unanswered(entry.payload())) {
                open.put(subject, entry);
                continue;
            }
            answers.computeIfAbsent(subject, key -> new ArrayList<>()).add(entry);
            open.remove(subject);
        }
        List<SessionProjection.Settled> ledger = new ArrayList<>();
        answers.forEach((subject, given) -> ledger.add(new SessionProjection.Settled(subject,
                given.getLast().sequence(),
                given.subList(0, given.size() - 1).stream().map(MemoryEntry::sequence).toList())));
        if (ledger.stream().allMatch(settled -> settled.replaced().isEmpty())) {
            return Optional.empty();
        }
        ledger.sort((left, right) -> Long.compare(left.sequence(), right.sequence()));
        List<SessionProjection.Open> asked = open.entrySet().stream()
                .map(question -> new SessionProjection.Open(question.getKey(), question.getValue().sequence()))
                .sorted((left, right) -> Long.compare(left.sequence(), right.sequence()))
                .toList();
        return Optional.of(SessionProjection.of(slice, watermark, ALGORITHM, ledger, asked, kept, narrative(ledger)));
    }

    /** Each replaced answer and the one that replaced it, oldest first, until the bound; the rest are counted. */
    private String narrative(List<SessionProjection.Settled> ledger) {
        List<String> pairs = new ArrayList<>();
        for (SessionProjection.Settled settled : ledger) {
            settled.replaced().forEach(older -> pairs.add("e" + older + " by e" + settled.sequence()));
        }
        StringBuilder text = new StringBuilder(NARRATIVE_HEADING);
        for (int i = 0; i < pairs.size(); i++) {
            String next = (i == 0 ? " " : ", ") + pairs.get(i);
            String rest = i + 1 < pairs.size() ? " and " + (pairs.size() - i - 1) + " more." : ".";
            if (this.estimator.estimate(text + next + rest) > this.narrativeTokens) {
                return i == 0 ? "" : text.append(" and ").append(pairs.size() - i).append(" more.").toString();
            }
            text.append(next);
        }
        return text.append('.').toString();
    }
}
