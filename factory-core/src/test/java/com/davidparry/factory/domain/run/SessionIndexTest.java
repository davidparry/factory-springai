package com.davidparry.factory.domain.run;

import java.time.Clock;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.domain.memory.MemoryConflictException;
import com.davidparry.factory.domain.memory.MemoryEntry;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.SessionIndex.SessionRef;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

class SessionIndexTest {

    private static final WorkId BILLING = new WorkId("REQ-1");

    private static final WorkId LEDGER = new WorkId("REQ-2");

    private final InMemoryMemoryStore memory = new InMemoryMemoryStore(Clock.systemUTC());

    private final SessionIndex index = new SessionIndex(this.memory);

    @Test
    void aWorkIsRecordedOnceAndOpensByItsServerSessionId() {
        assertThat(this.index.list()).isEmpty();
        assertThat(SessionIndex.reserved(BILLING)).isFalse();

        this.index.record(BILLING);
        this.index.record(BILLING);
        this.index.record(new WorkId("REQ 1"));

        assertThat(this.index.list()).extracting(SessionRef::serverSessionId, SessionRef::clientId)
                .containsExactly(tuple("REQ-1", null), tuple("REQ 1", null));
        assertThat(this.index.find("REQ-1")).contains(new SessionRef("REQ-1", null));
        assertThat(this.index.find("REQ 1")).contains(new SessionRef("REQ 1", null));
        assertThat(this.index.find("missing")).isEmpty();
    }

    @Test
    void aClientIdBindsToTheWorkAndEitherIdFindsIt() {
        this.index.record(BILLING);
        this.index.record(LEDGER);
        this.index.bind("  web-1 ", BILLING);
        this.index.bind("web-1", BILLING);
        this.index.bind("web-2", LEDGER);

        assertThat(this.index.find("web-1")).contains(new SessionRef("REQ-1", "web-1"));
        assertThat(this.index.find("REQ-2")).contains(new SessionRef("REQ-2", "web-2"));
        assertThat(this.index.find("web-2")).contains(new SessionRef("REQ-2", "web-2"));
        assertThat(this.memory.visible(SessionIndex.WORK, MemoryId.SESSIONS)).hasSize(2);
        assertThat(this.memory.history(SessionIndex.WORK)).filteredOn(MemoryEntry::hidden).hasSize(2);
    }

    @Test
    void aClientIdMayBeTheWorkIdItNames() {
        this.index.bind("REQ-1", BILLING);
        this.index.bind("REQ-1", BILLING);

        assertThat(this.index.find("REQ-1")).contains(new SessionRef("REQ-1", "REQ-1"));
    }

    @Test
    void aCrossBindingIsRefusedAndWritesNothingNew() {
        this.index.bind("web-1", BILLING);
        long head = this.memory.head(SessionIndex.WORK);

        assertThatThrownBy(() -> this.index.bind("web-2", BILLING))
                .hasMessage("Session REQ-1 is bound to client id web-1");
        assertThatThrownBy(() -> this.index.bind("REQ-1", LEDGER))
                .hasMessage("Client id REQ-1 is already a server session id");
        assertThatThrownBy(() -> this.index.record(new WorkId("web-1")))
                .hasMessage("Server session id web-1 is already a client id");
        assertThatThrownBy(() -> this.index.bind(null, LEDGER)).hasMessage("A client id is required");
        assertThatThrownBy(() -> this.index.bind("  ", LEDGER)).hasMessage("A client id is required");
        assertThatThrownBy(() -> this.index.record(SessionIndex.WORK))
                .hasMessage("The work id factory-sessions is reserved");
        assertThatThrownBy(() -> this.index.bind("web-3", SessionIndex.WORK))
                .hasMessage("The work id factory-sessions is reserved");

        assertThat(SessionIndex.reserved(SessionIndex.WORK)).isTrue();
        assertThat(this.memory.head(SessionIndex.WORK)).isEqualTo(head);
        assertThat(this.index.list()).containsExactly(new SessionRef("REQ-1", "web-1"));
    }

    @Test
    void aReusedClientIdNamesEverySessionAndTheServerSessionIdNamesOne() {
        this.index.bind("web-1", BILLING);
        this.index.bind("web-1", LEDGER);

        assertThat(this.index.matching("web-1")).containsExactly(
                new SessionRef("REQ-1", "web-1"), new SessionRef("REQ-2", "web-1"));
        assertThat(this.index.find("web-1")).isEmpty();
        assertThat(this.index.find("REQ-1")).contains(new SessionRef("REQ-1", "web-1"));
        assertThat(this.index.matching("REQ-2")).containsExactly(new SessionRef("REQ-2", "web-1"));
    }

    @Test
    void aServerSessionIdWinsWhenAClientIdRepeatsIt() {
        this.memory.append(SessionIndex.WORK, 0, SessionIndex.PRODUCER, List.of(
                SessionIndex.entry("REQ-1", "web-1"), SessionIndex.entry("web-1", "other")));

        assertThat(this.index.find("web-1")).contains(new SessionRef("web-1", "other"));
        assertThat(this.index.find("other")).contains(new SessionRef("web-1", "other"));
    }

    @Test
    void aWriteThatMeetsAnotherIsTriedAgainAtTheNewHead() {
        InMemoryMemoryStore racing = new InMemoryMemoryStore(Clock.systemUTC()) {
            private boolean raced;

            @Override
            public List<MemoryEntry> append(WorkId work, long expectedHead, Producer producer,
                    List<NewEntry> entries) {
                if (!this.raced && work.equals(SessionIndex.WORK)) {
                    this.raced = true;
                    super.append(work, expectedHead, Producer.source("another-replica"),
                            List.of(SessionIndex.entry("REQ-9", null)));
                }
                return super.append(work, expectedHead, producer, entries);
            }
        };
        SessionIndex index = new SessionIndex(racing);

        index.record(BILLING);

        assertThat(index.list()).extracting(SessionRef::serverSessionId).containsExactly("REQ-9", "REQ-1");
    }

    @Test
    void aBindThatMeetsAnotherHidesAtTheNewHead() {
        InMemoryMemoryStore racing = new InMemoryMemoryStore(Clock.systemUTC()) {
            private boolean raced;

            @Override
            public MemoryEntry hide(WorkId work, long expectedHead, long sequence) {
                if (!this.raced) {
                    this.raced = true;
                    super.append(work, expectedHead, Producer.source("another-replica"),
                            List.of(SessionIndex.entry("REQ-9", null)));
                }
                return super.hide(work, expectedHead, sequence);
            }
        };
        racing.append(SessionIndex.WORK, 0, SessionIndex.PRODUCER, List.of(SessionIndex.entry("REQ-1", null)));
        SessionIndex index = new SessionIndex(racing);

        index.bind("web-1", BILLING);

        assertThat(index.find("web-1")).contains(new SessionRef("REQ-1", "web-1"));
        assertThat(index.find("REQ-9")).contains(new SessionRef("REQ-9", null));
    }

    @Test
    void anIndexThatKeepsMovingIsGivenUpOn() {
        InMemoryMemoryStore busy = new InMemoryMemoryStore(Clock.systemUTC()) {
            @Override
            public List<MemoryEntry> append(WorkId work, long expectedHead, Producer producer,
                    List<NewEntry> entries) {
                throw new MemoryConflictException(work, expectedHead, expectedHead + 1, producer);
            }
        };

        assertThatThrownBy(() -> new SessionIndex(busy).record(BILLING)).isInstanceOf(MemoryConflictException.class);
    }
}
