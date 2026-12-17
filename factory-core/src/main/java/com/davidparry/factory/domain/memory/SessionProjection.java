package com.davidparry.factory.domain.memory;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * What a prompt reads of an advisory slice in place of its entries up to {@code watermark}: the
 * newest answer to each question, each question asked and not answered since, and the entries kept
 * as they are, all named by sequence so the prompt shows their exact text, then a narrative naming
 * the answers a newer one replaced. It is published as one entry on {@link MemoryId#SESSION_VIEW},
 * and the entries written after its watermark are read as they are until the next projection.
 *
 * @param slice the slice projected, such as {@code prior-qa}
 * @param watermark the board head the projection covers
 * @param algorithm the version of the reduction that built it
 * @param ledger the newest answer to each question, oldest first, with the older answers it replaced
 * @param open the questions asked and not answered since, oldest first
 * @param kept entries kept as they are, such as an earlier compactor's summary, oldest first
 * @param narrative the replaced answers by sequence, within the projection's token bound; may be empty
 * @param digest the SHA-256 of all of the above but the watermark, so an unchanged projection is not
 *        published again
 */
public record SessionProjection(String slice, long watermark, int algorithm, List<Settled> ledger, List<Open> open,
        List<Long> kept, String narrative, String digest) {

    /** The longest subject a projection records; the reduction itself compares whole subjects. */
    static final int SUBJECT_LENGTH = 80;

    public SessionProjection {
        Objects.requireNonNull(slice, "slice");
        if (watermark < 0) {
            throw new IllegalArgumentException("A projection covers a head of at least 0, not " + watermark);
        }
        ledger = ledger == null ? List.of() : List.copyOf(ledger);
        open = open == null ? List.of() : List.copyOf(open);
        kept = kept == null ? List.of() : List.copyOf(kept);
        narrative = narrative == null ? "" : narrative;
        Objects.requireNonNull(digest, "digest");
    }

    /** A projection whose digest is computed from what it holds. */
    public static SessionProjection of(MemoryId slice, long watermark, int algorithm, List<Settled> ledger,
            List<Open> open, List<Long> kept, String narrative) {
        StringBuilder canonical = new StringBuilder().append(algorithm).append('|').append(slice.value());
        canonical.append("|S:");
        ledger.forEach(settled -> canonical.append(settled.sequence()).append(settled.replaced()).append(';'));
        canonical.append("|O:");
        open.forEach(asked -> canonical.append(asked.sequence()).append(';'));
        canonical.append("|K:").append(kept).append("|N:").append(narrative);
        return new SessionProjection(slice.value(), watermark, algorithm, ledger, open, kept, narrative,
                TextDigest.sha256(canonical.toString()));
    }

    /** Whether this is a projection of {@code slice}. */
    public boolean projects(MemoryId slice) {
        return this.slice.equals(slice.value());
    }

    /** The sequences of the entries a prompt shows, oldest first. */
    public List<Long> shown() {
        List<Long> shown = new ArrayList<>();
        this.ledger.forEach(settled -> shown.add(settled.sequence()));
        this.open.forEach(asked -> shown.add(asked.sequence()));
        shown.addAll(this.kept);
        return shown.stream().sorted().toList();
    }

    /** Every sequence the projection names: the entries it shows and the answers they replaced. */
    public Set<Long> sources() {
        Set<Long> sources = new LinkedHashSet<>(shown());
        this.ledger.forEach(settled -> sources.addAll(settled.replaced()));
        return sources;
    }

    /** The answers a newer answer to the same question replaced, by sequence, oldest first. */
    public List<Long> replaced() {
        return this.ledger.stream().flatMap(settled -> settled.replaced().stream()).sorted().toList();
    }

    /**
     * The newest answer to one question.
     *
     * @param subject the question, as {@link Questions#subjectOf} files it, cut to a readable length
     * @param sequence the entry that holds the answer
     * @param replaced older answers to the same question, oldest first
     */
    public record Settled(String subject, long sequence, List<Long> replaced) {

        public Settled {
            subject = shortened(subject);
            replaced = replaced == null ? List.of() : List.copyOf(replaced);
        }
    }

    /**
     * A question asked and not answered since.
     *
     * @param subject the question, as {@link Questions#subjectOf} files it, cut to a readable length
     * @param sequence the entry that asks it
     */
    public record Open(String subject, long sequence) {

        public Open {
            subject = shortened(subject);
        }
    }

    private static String shortened(String subject) {
        Objects.requireNonNull(subject, "subject");
        return subject.length() <= SUBJECT_LENGTH ? subject : subject.substring(0, SUBJECT_LENGTH);
    }
}
