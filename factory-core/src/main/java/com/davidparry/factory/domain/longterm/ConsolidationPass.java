package com.davidparry.factory.domain.longterm;

import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import com.davidparry.factory.domain.memory.ContextId;

/**
 * After a run's proposals are admitted, joins a context's active level-0 propositions of one type
 * into one level-1 summary once at least {@code consolidateAfter} of them are active. The summary
 * supersedes that type's previous one on every pass, and the propositions it joins stay active.
 * Deterministic: the texts are joined, never rewritten by a model. {@link TopicViewBuilder} takes
 * its place when {@code factory.memory.v2.knowledge.enabled} is set.
 */
public final class ConsolidationPass implements Consolidator {

    static final String PRODUCER = "source:consolidation";

    private final PropositionRepository repository;

    private final LongTermSettings settings;

    public ConsolidationPass(PropositionRepository repository, LongTermSettings settings) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.settings = Objects.requireNonNull(settings, "settings");
    }

    @Override
    public void consolidate(ContextId context, Instant now) {
        Objects.requireNonNull(context, "context");
        Objects.requireNonNull(now, "now");
        List<Proposition> active = this.repository.query(PropositionQuery.forContext(context)
                .withStatuses(EnumSet.of(PropositionStatus.ACTIVE))
                .withLimit(Integer.MAX_VALUE), now);
        Map<KnowledgeType, List<Proposition>> byType = new LinkedHashMap<>();
        for (Proposition proposition : active) {
            if (proposition.level() == 0) {
                byType.computeIfAbsent(proposition.type(), type -> new ArrayList<>()).add(proposition);
            }
        }
        for (Map.Entry<KnowledgeType, List<Proposition>> group : byType.entrySet()) {
            if (group.getValue().size() >= this.settings.consolidateAfter()) {
                upsertSummary(context, group.getKey(), group.getValue(), now);
            }
        }
    }

    private void upsertSummary(ContextId context, KnowledgeType type, List<Proposition> members, Instant now) {
        String subject = SUBJECT_PREFIX + type.name().toLowerCase();
        this.repository.findBySubject(context, subject)
                .stream()
                .filter(existing -> existing.status() == PropositionStatus.ACTIVE)
                .forEach(existing -> this.repository.save(existing.withStatus(PropositionStatus.SUPERSEDED)));
        double confidence = members.stream().mapToDouble(Proposition::confidence).min().orElse(0);
        double importance = members.stream().mapToDouble(Proposition::importance).max().orElse(0);
        double decay = members.stream().mapToDouble(Proposition::decay).max().orElse(0);
        List<SourceRef> sources = members.stream().flatMap(member -> member.sources().stream()).distinct().toList();
        String text = members.stream().map(Proposition::text).collect(Collectors.joining("\n"));
        Proposition summary = Proposition.stated(context, subject, text, type, confidence, importance, decay, false,
                null, PRODUCER, now).withLevel(1).withSources(sources);
        this.repository.save(summary);
    }
}
