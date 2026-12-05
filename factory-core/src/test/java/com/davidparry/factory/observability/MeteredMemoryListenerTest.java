package com.davidparry.factory.observability;

import java.time.Clock;
import java.util.List;

import io.micrometer.core.instrument.Meter;
import io.micrometer.core.instrument.Tag;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.adapter.memory.ObservedMemoryStore;
import com.davidparry.factory.domain.memory.MemoryConflictException;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MeteredMemoryListenerTest {

    private static final WorkId WORK = new WorkId("work-c0ffee");

    private final SimpleMeterRegistry registry = new SimpleMeterRegistry();

    private final MemoryStore store = new ObservedMemoryStore(new InMemoryMemoryStore(Clock.systemUTC()),
            List.of(new MeteredMemoryListener(this.registry)));

    @Test
    void anAgentsAppendsAreCountedUnderItsIdOncePerWrite() {
        this.store.append(WORK, 0, Producer.agent("readiness"), List.of(entry("a"), entry("b")));
        this.store.append(WORK, 2, Producer.agent("readiness"), List.of(entry("c")));

        assertThat(count("readiness", "appended")).isEqualTo(2);
    }

    @Test
    void aWriteOfNothingIsNotCounted() {
        new MeteredMemoryListener(this.registry).onAppended(List.of());

        assertThat(this.registry.find(AppMeters.MEMORY_WRITE).counters()).isEmpty();
    }

    @Test
    void otherWritersAreCountedByKindBecauseTheirNamesAreOpenEnded() {
        this.store.append(WORK, 0, Producer.source("jira-PROJ-1234-fetcher"), List.of(entry("a")));
        this.store.append(WORK, 1, Producer.human(), List.of(entry("b")));

        assertThat(count("source", "appended")).isEqualTo(1);
        assertThat(count("human", "appended")).isEqualTo(1);
        assertThat(this.registry.find(AppMeters.MEMORY_WRITE).tag("step", "jira-PROJ-1234-fetcher").counter())
                .isNull();
    }

    @Test
    void hidesAndRefusedWritesHaveTheirOwnOutcomes() {
        this.store.append(WORK, 0, Producer.agent("readiness"), List.of(entry("a")));
        this.store.hide(WORK, 1, 1);
        assertThatThrownBy(() -> this.store.append(WORK, 0, Producer.agent("readiness"), List.of(entry("b"))))
                .isInstanceOf(MemoryConflictException.class);
        assertThatThrownBy(() -> this.store.hide(WORK, 0, 1)).isInstanceOf(MemoryConflictException.class);

        assertThat(count(MeteredMemoryListener.HIDE_STEP, "hidden")).isEqualTo(1);
        assertThat(count("readiness", "conflict")).isEqualTo(1);
        assertThat(count(MeteredMemoryListener.HIDE_STEP, "conflict")).isEqualTo(1);
    }

    @Test
    void memoryMetersCarryOnlyLowCardinalityTags() {
        this.store.append(WORK, 0, Producer.agent("readiness"), List.of(entry("Must do X.")));
        this.store.hide(WORK, 1, 1);

        List<Meter> meters = this.registry.find(AppMeters.MEMORY_WRITE).meters().stream().toList();
        assertThat(meters).isNotEmpty();
        for (Meter meter : meters) {
            assertThatCode(() -> MetricTagGuard.requireLowCardinality(meter.getId().getName(), meter.getId().getTags()))
                    .doesNotThrowAnyException();
            assertThat(meter.getId().getTags()).extracting(Tag::getValue)
                    .doesNotContain(WORK.value(), "Must do X.");
        }
    }

    private double count(String step, String outcome) {
        return this.registry.get(AppMeters.MEMORY_WRITE).tag("step", step).tag("outcome", outcome).counter().count();
    }

    private static NewEntry entry(String payload) {
        return new NewEntry(MemoryId.DECISIONS, "String", payload);
    }
}
