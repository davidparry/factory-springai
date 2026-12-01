package com.davidparry.factory.config;

import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

import com.davidparry.factory.adapter.memory.InMemoryContextRepository;
import com.davidparry.factory.domain.longterm.LongTermSettings;
import com.davidparry.factory.domain.memory.CompactSettings;
import com.davidparry.factory.domain.memory.MemoryId;

/**
 * {@code factory.memory}: the memory-context window, the long-term proposition settings, when board
 * slices are compacted, and whether board events carry payloads. Which backend holds each part is
 * chosen by {@code BackendSelection}, not here.
 *
 * @param context memory contexts, such as everything learned about one product
 * @param longTerm propositions learned from completed runs
 * @param compact when a board slice is hidden and summarised to fit later prompts
 * @param events what board-event publishers send
 */
@ConfigurationProperties("factory.memory")
public record MemoryProperties(Context context, LongTerm longTerm, Compact compact, Events events) {

    /** Whether board events carry each entry's payload; off unless set, since payloads hold requirement text. */
    public boolean includeEventPayload() {
        return this.events != null && Boolean.TRUE.equals(this.events.includePayload());
    }

    int contextWindowSize() {
        return this.context == null || this.context.windowSize() == null ? InMemoryContextRepository.DEFAULT_WINDOW_SIZE
                : this.context.windowSize();
    }

    LongTermSettings longTermSettings() {
        return this.longTerm == null ? LongTermSettings.defaults() : this.longTerm.toSettings();
    }

    CompactSettings compactSettings() {
        return this.compact == null ? CompactSettings.defaults() : this.compact.toSettings();
    }

    /** @param windowSize contexts held in memory before the least recently used is dropped */
    public record Context(Integer windowSize) {
    }

    /** Unset values take {@link LongTermSettings#defaults()}; see that record for each one. */
    public record LongTerm(Double admissionFloor, Double staleBelow, Double decisionDecay, Double answerImportance,
            Double decisionImportance, Integer searchLimit, Double similarQuestion, Integer consolidateAfter) {

        LongTermSettings toSettings() {
            LongTermSettings defaults = LongTermSettings.defaults();
            return new LongTermSettings(
                    this.admissionFloor == null ? defaults.admissionFloor() : this.admissionFloor,
                    this.staleBelow == null ? defaults.staleBelow() : this.staleBelow,
                    this.decisionDecay == null ? defaults.decisionDecay() : this.decisionDecay,
                    this.answerImportance == null ? defaults.answerImportance() : this.answerImportance,
                    this.decisionImportance == null ? defaults.decisionImportance() : this.decisionImportance,
                    this.searchLimit == null ? defaults.searchLimit() : this.searchLimit,
                    this.similarQuestion == null ? defaults.similarQuestion() : this.similarQuestion,
                    this.consolidateAfter == null ? defaults.consolidateAfter() : this.consolidateAfter);
        }
    }

    /** @param includePayload whether each event carries the entry's payload */
    public record Events(Boolean includePayload) {
    }

    /** Unset values take {@link CompactSettings#defaults()}; see that record for each one. */
    public record Compact(List<String> slices, Integer afterTokens, Integer keepTokens) {

        CompactSettings toSettings() {
            CompactSettings defaults = CompactSettings.defaults();
            List<MemoryId> slices = this.slices == null ? defaults.slices()
                    : this.slices.stream().map(MemoryId::new).toList();
            return new CompactSettings(slices,
                    this.afterTokens == null ? defaults.afterTokens() : this.afterTokens,
                    this.keepTokens == null ? defaults.keepTokens() : this.keepTokens);
        }
    }
}
