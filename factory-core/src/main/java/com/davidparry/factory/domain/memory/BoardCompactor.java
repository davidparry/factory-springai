package com.davidparry.factory.domain.memory;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import com.davidparry.factory.domain.model.TokenEstimator;

/**
 * Shrinks a board slice that has grown past a token cap: hides the oldest visible entries, then
 * appends one {@link #SUMMARY_TYPE} entry summarising what was hidden. It compacts only the slices
 * its {@link CompactSettings} name, and retries when another writer moved the head.
 *
 * <p>A slice is compacted once its visible entries exceed {@code afterTokens}; the newest that fit
 * in {@code keepTokens} stay visible, and the newest always does. The summary names how many
 * entries were hidden and repeats the newest of their payloads that fit in {@code keepTokens}.
 * {@link CompactSettings} takes advisory slices only, so slices a run resumes from, such as
 * attempts, are never hidden. With {@code factory.memory.v2.session-projection.enabled} a
 * {@link SessionProjector} takes this one's place and hides nothing.
 */
public final class BoardCompactor implements Compactor {

    public static final String SUMMARY_TYPE = "BoardSummary";

    public static final Producer PRODUCER = Producer.source("board-compactor");

    static final int TRIES = 8;

    private final MemoryStore memory;

    private final TokenEstimator estimator;

    private final CompactSettings settings;

    public BoardCompactor(MemoryStore memory, TokenEstimator estimator, CompactSettings settings) {
        this.memory = Objects.requireNonNull(memory, "memory");
        this.estimator = Objects.requireNonNull(estimator, "estimator");
        this.settings = Objects.requireNonNull(settings, "settings");
    }

    @Override
    public void compact(WorkId work) {
        Objects.requireNonNull(work, "work");
        for (MemoryId slice : this.settings.slices()) {
            compactSlice(work, slice);
        }
    }

    private void compactSlice(WorkId work, MemoryId slice) {
        MemoryConflictException last = null;
        for (int tries = 0; tries < TRIES; tries++) {
            try {
                tryCompact(work, slice);
                return;
            }
            catch (MemoryConflictException conflict) {
                last = conflict;
            }
        }
        throw last;
    }

    private void tryCompact(WorkId work, MemoryId slice) {
        List<MemoryEntry> visible = this.memory.visible(work, slice);
        if (tokens(visible) <= this.settings.afterTokens()) {
            return;
        }
        List<MemoryEntry> keep = newestThatFit(visible);
        if (keep.size() == visible.size()) {
            return;
        }
        List<MemoryEntry> hidden = visible.subList(0, visible.size() - keep.size());
        for (MemoryEntry entry : hidden) {
            BoardFence.hide(this.memory, work, this.memory.head(work), entry.sequence());
        }
        BoardFence.append(this.memory, work, this.memory.head(work), PRODUCER,
                List.of(new NewEntry(slice, SUMMARY_TYPE, summary(slice, hidden))));
    }

    /** Newest first until another would exceed keep-tokens; the newest is always kept. */
    private List<MemoryEntry> newestThatFit(List<MemoryEntry> visible) {
        List<MemoryEntry> keep = new ArrayList<>();
        int used = 0;
        for (int i = visible.size() - 1; i >= 0; i--) {
            int cost = this.estimator.estimate(visible.get(i).payload());
            if (!keep.isEmpty() && used + cost > this.settings.keepTokens()) {
                break;
            }
            keep.addFirst(visible.get(i));
            used += cost;
        }
        return keep;
    }

    private String summary(MemoryId slice, List<MemoryEntry> hidden) {
        String header = "Compacted " + hidden.size() + " earlier " + slice + " entries.";
        StringBuilder text = new StringBuilder(header);
        int used = this.estimator.estimate(header);
        for (int i = hidden.size() - 1; i >= 0; i--) {
            String payload = hidden.get(i).payload().strip();
            int cost = this.estimator.estimate(payload) + 2;
            if (used + cost > this.settings.keepTokens()) {
                break;
            }
            text.append("\n\n").append(payload);
            used += cost;
        }
        return text.toString();
    }

    private int tokens(List<MemoryEntry> entries) {
        return entries.stream().mapToInt(entry -> this.estimator.estimate(entry.payload())).sum();
    }
}
