package com.davidparry.factory.domain.longterm;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import com.davidparry.factory.domain.memory.ContextId;

/**
 * One piece of long-term knowledge, after DICE's {@code Proposition}: a statement scoped to a
 * {@link ContextId}, with how sure we are of it, how much it matters, and how fast it fades.
 *
 * @param id assigned by the repository; null before the first save
 * @param subject what the statement is about, such as the question it answers; a newer statement
 *        about the same subject supersedes this one. {@link #key()} reads it as a {@link FactKey}
 * @param decay per-day fading rate; 0 never fades
 * @param level 0 for a statement drawn straight from the board; higher for abstractions
 * @param producer who first stated it, as {@code Producer#toString()} renders it
 * @param revised when the content was last stated or reinforced; decay runs from here
 * @param lastAccessed when it was last put in a prompt or returned by a search
 * @param authority how much it counts against a disagreeing statement; when absent,
 *        {@link Authority#of} reads it from the producer
 * @param validity when it held; when absent, from its creation on
 */
public record Proposition(UUID id, ContextId context, String subject, String text, KnowledgeType type,
        double confidence, double importance, double decay, int level, PropositionStatus status, boolean pinned,
        int reinforceCount, List<SourceRef> sources, String producer, Instant created, Instant revised,
        Instant lastAccessed, Authority authority, Validity validity) {

    /** DICE's decay constant: effective confidence is {@code confidence * e^(-decay * K * days)}. */
    public static final double DECAY_K = 2.0;

    private static final double MILLIS_PER_DAY = Duration.ofDays(1).toMillis();

    public Proposition {
        Objects.requireNonNull(context, "context");
        requireText(subject, "subject");
        requireText(text, "text");
        Objects.requireNonNull(type, "type");
        requireUnit(confidence, "confidence");
        requireUnit(importance, "importance");
        if (!(decay >= 0) || level < 0 || reinforceCount < 0) {
            throw new IllegalArgumentException("Decay, level and reinforcements cannot be negative");
        }
        Objects.requireNonNull(status, "status");
        sources = sources == null ? List.of() : List.copyOf(sources);
        requireText(producer, "producer");
        Objects.requireNonNull(created, "created");
        Objects.requireNonNull(revised, "revised");
        lastAccessed = lastAccessed == null ? revised : lastAccessed;
        authority = authority == null ? Authority.of(producer) : authority;
        validity = validity == null ? Validity.since(created) : validity;
    }

    /** A new, unsaved proposition stated now, with the authority of its producer. */
    public static Proposition stated(ContextId context, String subject, String text, KnowledgeType type,
            double confidence, double importance, double decay, boolean pinned, SourceRef source, String producer,
            Instant now) {
        return new Proposition(null, context, subject, text, type, confidence, importance, decay, 0,
                PropositionStatus.ACTIVE, pinned, 0, source == null ? List.of() : List.of(source), producer, now, now,
                now, null, null);
    }

    /** What this statement is about, read from its subject. */
    public FactKey key() {
        return FactKey.parse(this.subject);
    }

    /** Confidence after fading since the last revision. A pinned proposition does not fade. */
    public double effectiveConfidence(Instant now) {
        if (this.pinned || this.decay == 0) {
            return this.confidence;
        }
        double days = Math.max(0, now.toEpochMilli() - this.revised.toEpochMilli()) / MILLIS_PER_DAY;
        return this.confidence * Math.exp(-this.decay * DECAY_K * days);
    }

    /**
     * The same statement made again counts as independent evidence: confidence combines as
     * {@code 1 - (1 - a)(1 - b)}, the sources are joined, and fading starts over.
     */
    public Proposition absorbEvidence(Proposition evidence, Instant now) {
        double combined = 1 - (1 - this.confidence) * (1 - evidence.confidence());
        return new Proposition(this.id, this.context, this.subject, this.text, this.type, combined,
                Math.max(this.importance, evidence.importance()), this.decay, this.level, PropositionStatus.ACTIVE,
                this.pinned || evidence.pinned(), this.reinforceCount + 1, joined(evidence), this.producer,
                this.created, now, this.lastAccessed, this.authority, this.validity);
    }

    /**
     * The same statement made again, counted by origin: the sources are joined, and only evidence
     * from an origin group this one does not hold yet combines confidence as
     * {@code 1 - (1 - a)(1 - b)}, counts as a reinforcement and starts fading over. Restating what
     * one origin already said changes nothing but the sources. The authority becomes the stronger of
     * the two; the status and validity stay.
     */
    public Proposition corroborate(Proposition evidence, Instant now) {
        Set<String> held = this.sources.stream().map(SourceRef::originGroup).collect(Collectors.toSet());
        boolean independent = evidence.sources().stream().map(SourceRef::originGroup).anyMatch(group -> !held.contains(group));
        double confidence = independent ? 1 - (1 - this.confidence) * (1 - evidence.confidence()) : this.confidence;
        Authority stronger = evidence.authority().atLeast(this.authority) ? evidence.authority() : this.authority;
        return new Proposition(this.id, this.context, this.subject, this.text, this.type, confidence,
                Math.max(this.importance, evidence.importance()), this.decay, this.level, this.status,
                this.pinned || evidence.pinned(), this.reinforceCount + (independent ? 1 : 0), joined(evidence),
                this.producer, this.created, independent ? now : this.revised, this.lastAccessed, stronger,
                this.validity);
    }

    public Proposition withStatus(PropositionStatus status) {
        return new Proposition(this.id, this.context, this.subject, this.text, this.type, this.confidence,
                this.importance, this.decay, this.level, status, this.pinned, this.reinforceCount, this.sources,
                this.producer, this.created, this.revised, this.lastAccessed, this.authority, this.validity);
    }

    /** No longer current from {@code at}: {@code status} instead of active, and its validity closed. */
    public Proposition retired(PropositionStatus status, Instant at) {
        return new Proposition(this.id, this.context, this.subject, this.text, this.type, this.confidence,
                this.importance, this.decay, this.level, status, this.pinned, this.reinforceCount, this.sources,
                this.producer, this.created, this.revised, this.lastAccessed, this.authority,
                this.validity.closedAt(at));
    }

    public Proposition withId(UUID id) {
        Objects.requireNonNull(id, "id");
        return new Proposition(id, this.context, this.subject, this.text, this.type, this.confidence,
                this.importance, this.decay, this.level, this.status, this.pinned, this.reinforceCount, this.sources,
                this.producer, this.created, this.revised, this.lastAccessed, this.authority, this.validity);
    }

    public Proposition withSubject(String subject) {
        return new Proposition(this.id, this.context, subject, this.text, this.type, this.confidence,
                this.importance, this.decay, this.level, this.status, this.pinned, this.reinforceCount, this.sources,
                this.producer, this.created, this.revised, this.lastAccessed, this.authority, this.validity);
    }

    public Proposition withLevel(int level) {
        return new Proposition(this.id, this.context, this.subject, this.text, this.type, this.confidence,
                this.importance, this.decay, level, this.status, this.pinned, this.reinforceCount, this.sources,
                this.producer, this.created, this.revised, this.lastAccessed, this.authority, this.validity);
    }

    public Proposition withSources(List<SourceRef> sources) {
        return new Proposition(this.id, this.context, this.subject, this.text, this.type, this.confidence,
                this.importance, this.decay, this.level, this.status, this.pinned, this.reinforceCount, sources,
                this.producer, this.created, this.revised, this.lastAccessed, this.authority, this.validity);
    }

    public Proposition withAuthority(Authority authority) {
        Objects.requireNonNull(authority, "authority");
        return new Proposition(this.id, this.context, this.subject, this.text, this.type, this.confidence,
                this.importance, this.decay, this.level, this.status, this.pinned, this.reinforceCount, this.sources,
                this.producer, this.created, this.revised, this.lastAccessed, authority, this.validity);
    }

    public Proposition accessed(Instant now) {
        return new Proposition(this.id, this.context, this.subject, this.text, this.type, this.confidence,
                this.importance, this.decay, this.level, this.status, this.pinned, this.reinforceCount, this.sources,
                this.producer, this.created, this.revised, now, this.authority, this.validity);
    }

    /** Whether two statements say the same thing, ignoring case and spacing. */
    public boolean sameStatementAs(Proposition other) {
        return normalized(this.text).equals(normalized(other.text()));
    }

    static String normalized(String text) {
        return text.strip().replaceAll("\\s+", " ").toLowerCase(java.util.Locale.ROOT);
    }

    @Override
    public String toString() {
        return "Proposition[id=%s, context=%s, type=%s, status=%s, confidence=%.2f, pinned=%s, reinforced=%d, authority=%s]"
                .formatted(this.id, this.context, this.type, this.status, this.confidence, this.pinned,
                        this.reinforceCount, this.authority);
    }

    private List<SourceRef> joined(Proposition evidence) {
        List<SourceRef> joined = new ArrayList<>(this.sources);
        evidence.sources().stream().filter(source -> !joined.contains(source)).forEach(joined::add);
        return joined;
    }

    private static void requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("A proposition needs a " + field);
        }
    }

    private static void requireUnit(double value, String field) {
        if (!(value >= 0 && value <= 1)) {
            throw new IllegalArgumentException("A proposition's " + field + " lies in [0, 1], not " + value);
        }
    }
}
