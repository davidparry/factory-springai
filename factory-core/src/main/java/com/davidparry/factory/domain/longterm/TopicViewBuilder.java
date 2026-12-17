package com.davidparry.factory.domain.longterm;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.ToIntFunction;
import java.util.stream.Stream;

import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.TextDigest;

/**
 * After a run's proposals are admitted, gives each type with at least {@code consolidateAfter}
 * active level-0 propositions one level-1 topic view under {@code summary:<type>}. The view names
 * its members by subject instead of repeating them, so it never says again what a prompt shows
 * beside it: the contested subjects first, so a conflict stays in view, then the active ones, as many
 * as fit the token budget, then how many it leaves out. Its first line carries a digest of the
 * members' ids, statuses, revisions and validity. While that is unchanged nothing is written;
 * otherwise the new view supersedes the old one, which stops holding.
 */
public final class TopicViewBuilder implements Consolidator {

    static final String PRODUCER = "source:topic-view";

    /** Part of every digest, so a change to how views are written rebuilds each view once. */
    static final String VERSION = "topic-view/1";

    private static final Comparator<Proposition> BY_SUBJECT = Comparator.comparing(Proposition::subject)
            .thenComparing(Proposition::id);

    private final PropositionRepository repository;

    private final LongTermSettings settings;

    private final ToIntFunction<String> tokens;

    private final int tokenBudget;

    public TopicViewBuilder(PropositionRepository repository, LongTermSettings settings, ToIntFunction<String> tokens,
            int tokenBudget) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.tokens = Objects.requireNonNull(tokens, "tokens");
        if (tokenBudget < 1) {
            throw new IllegalArgumentException("A topic view needs a token budget of at least 1, not " + tokenBudget);
        }
        this.tokenBudget = tokenBudget;
    }

    @Override
    public void consolidate(ContextId context, Instant now) {
        Objects.requireNonNull(context, "context");
        Objects.requireNonNull(now, "now");
        Map<KnowledgeType, List<Proposition>> byType = new EnumMap<>(KnowledgeType.class);
        this.repository.query(PropositionQuery.forContext(context)
                        .withStatuses(EnumSet.of(PropositionStatus.ACTIVE, PropositionStatus.CONTESTED))
                        .withLevels(0, 0)
                        .withLimit(Integer.MAX_VALUE), now)
                .forEach(proposition -> byType.computeIfAbsent(proposition.type(), type -> new ArrayList<>())
                        .add(proposition));
        byType.forEach((type, held) -> {
            List<Proposition> members = only(held, PropositionStatus.ACTIVE);
            if (members.size() >= this.settings.consolidateAfter()) {
                publish(context, type, only(held, PropositionStatus.CONTESTED), members, now);
            }
        });
    }

    private void publish(ContextId context, KnowledgeType type, List<Proposition> contested, List<Proposition> members,
            Instant now) {
        String subject = SUBJECT_PREFIX + type.name().toLowerCase(Locale.ROOT);
        String text = render(type, contested, members);
        Optional<Proposition> current = this.repository.findBySubject(context, subject).stream()
                .filter(view -> view.status() == PropositionStatus.ACTIVE)
                .findFirst();
        if (current.isPresent() && current.get().text().equals(text)) {
            return;
        }
        current.ifPresent(view -> this.repository.save(view.retired(PropositionStatus.SUPERSEDED, now)));
        double confidence = members.stream().mapToDouble(Proposition::confidence).min().orElseThrow();
        double importance = members.stream().mapToDouble(Proposition::importance).max().orElseThrow();
        double decay = members.stream().mapToDouble(Proposition::decay).max().orElseThrow();
        List<SourceRef> sources = members.stream().flatMap(member -> member.sources().stream()).distinct().toList();
        this.repository.save(Proposition.stated(context, subject, text, type, confidence, importance, decay, false, null,
                PRODUCER, now).withLevel(1).withSources(sources).withAuthority(Authority.INFERENCE));
    }

    /** The header, then each line that still fits the budget, then how many lines did not fit. */
    private String render(KnowledgeType type, List<Proposition> contested, List<Proposition> members) {
        String name = type.name().charAt(0) + type.name().substring(1).toLowerCase(Locale.ROOT);
        String header = "%s knowledge, %d facts%s (view %s):".formatted(name, members.size(),
                contested.isEmpty() ? "" : ", " + contested.size() + " contested", digest(contested, members));
        List<String> lines = new ArrayList<>();
        contested.forEach(proposition -> lines.add("- " + proposition.subject() + " (contested)"));
        members.forEach(proposition -> lines.add("- " + proposition.subject()));
        String text = assemble(header, lines, 0);
        for (int shown = 1; shown <= lines.size(); shown++) {
            String longer = assemble(header, lines, shown);
            if (this.tokens.applyAsInt(longer) > this.tokenBudget) {
                break;
            }
            text = longer;
        }
        return text;
    }

    private static String assemble(String header, List<String> lines, int shown) {
        StringBuilder text = new StringBuilder(header);
        lines.subList(0, shown).forEach(line -> text.append('\n').append(line));
        if (shown < lines.size()) {
            text.append("\n(").append(lines.size() - shown).append(" more not listed)");
        }
        return text.toString();
    }

    private static String digest(List<Proposition> contested, List<Proposition> members) {
        StringBuilder basis = new StringBuilder(VERSION);
        Stream.concat(contested.stream(), members.stream()).forEach(proposition -> basis.append('\n')
                .append(proposition.id()).append('|').append(proposition.status()).append('|')
                .append(proposition.revised()).append('|').append(proposition.validity().from()));
        return TextDigest.sha256(basis.toString()).substring(0, 12);
    }

    private static List<Proposition> only(List<Proposition> held, PropositionStatus status) {
        return held.stream().filter(proposition -> proposition.status() == status).sorted(BY_SUBJECT).toList();
    }
}
