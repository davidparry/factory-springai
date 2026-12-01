package com.davidparry.factory.adapter.memory;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.memory.MemoryConflictException;
import com.davidparry.factory.domain.memory.MemoryEntry;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryListener;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ObservedMemoryStoreTest {

    private static final WorkId WORK = new WorkId("work-1");

    private static final Producer READINESS = Producer.agent("readiness");

    private final RecordingListener recorder = new RecordingListener();

    @Test
    void listenersHearEveryAcceptedAppendAndHide() {
        MemoryStore store = observed(this.recorder);

        List<MemoryEntry> appended = store.append(WORK, 0, READINESS, List.of(decision("first"), decision("second")));
        MemoryEntry hidden = store.hide(WORK, 2, 1);

        assertThat(this.recorder.appended).containsExactly(appended);
        assertThat(this.recorder.hidden).containsExactly(hidden);
        assertThat(this.recorder.conflicts).isEmpty();
        assertThat(store.head(WORK)).isEqualTo(3);
        assertThat(store.history(WORK)).hasSize(2);
        assertThat(store.visible(WORK, MemoryId.DECISIONS)).extracting(MemoryEntry::payload).containsExactly("second");
        assertThat(store.latest(WORK, MemoryId.DECISIONS)).map(MemoryEntry::payload).contains("second");
    }

    @Test
    void aRefusedAppendIsHeardAsAConflictAndStillThrown() {
        MemoryStore store = observed(this.recorder);
        store.append(WORK, 0, READINESS, List.of(decision("first")));

        assertThatThrownBy(() -> store.append(WORK, 0, READINESS, List.of(decision("stale"))))
                .isInstanceOf(MemoryConflictException.class);

        assertThat(this.recorder.appended).hasSize(1);
        assertThat(this.recorder.conflicts).singleElement()
                .satisfies(conflict -> assertThat(conflict.producer()).contains(READINESS));
    }

    @Test
    void aRefusedHideIsHeardAsAConflictAndStillThrown() {
        MemoryStore store = observed(this.recorder);
        store.append(WORK, 0, READINESS, List.of(decision("first")));

        assertThatThrownBy(() -> store.hide(WORK, 0, 1)).isInstanceOf(MemoryConflictException.class);

        assertThat(this.recorder.hidden).isEmpty();
        assertThat(this.recorder.conflicts).singleElement()
                .satisfies(conflict -> assertThat(conflict.producer()).isEmpty());
    }

    @Test
    void aListenerThatThrowsNeitherFailsTheWriteNorSilencesTheOthers() {
        MemoryListener broken = new MemoryListener() {
            @Override
            public void onAppended(List<MemoryEntry> entries) {
                throw new IllegalStateException("dashboard is down");
            }

            @Override
            public void onConflict(MemoryConflictException conflict) {
                throw new IllegalStateException("dashboard is down");
            }
        };
        MemoryStore store = observed(broken, this.recorder);

        List<MemoryEntry> appended = store.append(WORK, 0, READINESS, List.of(decision("first")));

        assertThat(store.history(WORK)).isEqualTo(appended);
        assertThat(this.recorder.appended).containsExactly(appended);
        assertThatThrownBy(() -> store.append(WORK, 0, READINESS, List.of(decision("stale"))))
                .as("the caller sees the refusal, not the listener's failure")
                .isInstanceOf(MemoryConflictException.class);
        assertThat(this.recorder.conflicts).hasSize(1);
    }

    private static MemoryStore observed(MemoryListener... listeners) {
        return new ObservedMemoryStore(new InMemoryMemoryStore(Clock.systemUTC()), List.of(listeners));
    }

    private static NewEntry decision(String payload) {
        return new NewEntry(MemoryId.DECISIONS, "Verdict", payload);
    }

    private static final class RecordingListener implements MemoryListener {

        private final List<List<MemoryEntry>> appended = new ArrayList<>();

        private final List<MemoryEntry> hidden = new ArrayList<>();

        private final List<MemoryConflictException> conflicts = new ArrayList<>();

        @Override
        public void onAppended(List<MemoryEntry> entries) {
            this.appended.add(entries);
        }

        @Override
        public void onHidden(MemoryEntry entry) {
            this.hidden.add(entry);
        }

        @Override
        public void onConflict(MemoryConflictException conflict) {
            this.conflicts.add(conflict);
        }
    }
}
