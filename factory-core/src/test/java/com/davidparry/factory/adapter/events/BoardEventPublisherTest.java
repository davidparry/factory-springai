package com.davidparry.factory.adapter.events;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.memory.MemoryEntry;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.PassLocks;
import com.davidparry.factory.observability.AppMeters;
import com.davidparry.factory.testsupport.JsonFixtures;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

class BoardEventPublisherTest {

    private static final BoardEventCodec CODEC = new BoardEventCodec(JsonFixtures.MAPPER);

    private final SimpleMeterRegistry registry = new SimpleMeterRegistry();

    private final List<Map.Entry<String, String>> sent = new ArrayList<>();

    @Test
    void eachAppendedEntryIsSentUnderItsWork() {
        publisher(false).onAppended(List.of(entry("REQ-1", 1), entry("REQ-2", 1)));

        assertThat(this.sent).extracting(Map.Entry::getKey).containsExactly("REQ-1", "REQ-2");
        assertThat(this.sent).extracting(sent -> CODEC.decode(sent.getValue()).payload()).containsOnlyNulls();
        assertThat(count("sent")).isEqualTo(2);
    }

    @Test
    void thePayloadIsSentWhenTheSettingIsOn() {
        publisher(true).onAppended(List.of(entry("REQ-1", 1)));

        assertThat(CODEC.decode(this.sent.getFirst().getValue()).payload()).isEqualTo("Must charge in EUR.");
    }

    @Test
    void aHiddenEntryIsSentAsAHide() {
        publisher(true).onHidden(entry("REQ-1", 2).asHidden());

        BoardEvent event = CODEC.decode(this.sent.getFirst().getValue());
        assertThat(event.kind()).isEqualTo(BoardEvent.Kind.HIDDEN);
        assertThat(event.payload()).isNull();
    }

    @Test
    void theRunEnginesCheckpointsAreNotSent() {
        MemoryEntry checkpoint = new MemoryEntry(new WorkId("REQ-1"), 2, MemoryId.CHECKPOINTS, "ResumeState", "{}",
                Producer.source("checkpoints"), Instant.parse("2026-11-23T12:00:00Z"), false);

        BoardEventPublisher publisher = publisher(true);
        publisher.onAppended(List.of(entry("REQ-1", 1), checkpoint));
        publisher.onHidden(checkpoint.asHidden());

        assertThat(this.sent).extracting(sent -> CODEC.decode(sent.getValue()).sequence()).containsExactly(1L);
        assertThat(count("sent")).isEqualTo(1);
    }

    @Test
    void theIndexOfWorksWaitingForAnswersIsNotSent() {
        MemoryEntry pending = new MemoryEntry(new WorkId("factory-pending-evaluation"), 1,
                MemoryId.PENDING_EVALUATION, "String", "REQ-1", Producer.source("pending-evaluation"),
                Instant.parse("2026-12-04T12:00:00Z"), false);

        BoardEventPublisher publisher = publisher(true);
        publisher.onAppended(List.of(pending, entry("REQ-1", 1)));
        publisher.onHidden(pending.asHidden());

        assertThat(this.sent).extracting(sent -> CODEC.decode(sent.getValue()).sequence()).containsExactly(1L);
        assertThat(count("sent")).isEqualTo(1);
    }

    @Test
    void theSessionDirectoryIsNotSent() {
        MemoryEntry session = new MemoryEntry(new WorkId("factory-sessions"), 1, MemoryId.SESSIONS, "String",
                "5 0 REQ-1", Producer.source("session-index"), Instant.parse("2026-12-05T12:00:00Z"), false);

        BoardEventPublisher publisher = publisher(true);
        publisher.onAppended(List.of(session, entry("REQ-1", 1)));
        publisher.onHidden(session.asHidden());

        assertThat(this.sent).extracting(sent -> CODEC.decode(sent.getValue()).sequence()).containsExactly(1L);
        assertThat(count("sent")).isEqualTo(1);
    }

    @Test
    void theTurnsOfWorksToRunAPassAreNotSent() {
        MemoryEntry lease = new MemoryEntry(PassLocks.board(new WorkId("REQ-1")), 1, MemoryId.PASS_LEASES, "Lease",
                "{\"owner\":\"a\",\"expiresAtMillis\":0}", Producer.source("run-driver"),
                Instant.parse("2026-12-15T12:00:00Z"), false);

        BoardEventPublisher publisher = publisher(true);
        publisher.onAppended(List.of(lease, entry("REQ-1", 1)));
        publisher.onHidden(lease.asHidden());

        assertThat(this.sent).extracting(sent -> CODEC.decode(sent.getValue()).sequence()).containsExactly(1L);
        assertThat(count("sent")).isEqualTo(1);
    }

    @Test
    void aPassOwnerOnTheWorkBoardIsNotSent() {
        MemoryEntry owner = new MemoryEntry(new WorkId("REQ-1"), 2, MemoryId.PASS_LEASES, "PassOwner", "token",
                Producer.source("run-driver"), Instant.parse("2026-12-15T12:00:00Z"), false);

        BoardEventPublisher publisher = publisher(true);
        publisher.onAppended(List.of(owner, entry("REQ-1", 1)));
        publisher.onHidden(owner.asHidden());

        assertThat(this.sent).extracting(sent -> CODEC.decode(sent.getValue()).sequence()).containsExactly(1L);
        assertThat(count("sent")).isEqualTo(1);
    }

    @Test
    void aFailedSendIsCountedAndTheRestStillGo() {
        BoardEventPublisher flaky = new BoardEventPublisher("kafka", CODEC, false, this.registry) {

            @Override
            protected void send(String key, String body) {
                if (CODEC.decode(body).sequence() == 1) {
                    throw new IllegalStateException("broker down");
                }
                BoardEventPublisherTest.this.sent.add(Map.entry(key, body));
            }
        };

        assertThatCode(() -> flaky.onAppended(List.of(entry("REQ-1", 1), entry("REQ-1", 2))))
            .doesNotThrowAnyException();
        assertThat(this.sent).hasSize(1);
        assertThat(count("failed")).isEqualTo(1);
        assertThat(count("sent")).isEqualTo(1);
    }

    private BoardEventPublisher publisher(boolean includePayload) {
        return new BoardEventPublisher("kafka", CODEC, includePayload, this.registry) {

            @Override
            protected void send(String key, String body) {
                BoardEventPublisherTest.this.sent.add(Map.entry(key, body));
            }
        };
    }

    private double count(String outcome) {
        return this.registry.counter(AppMeters.MEMORY_EVENT, "backend", "kafka", "outcome", outcome).count();
    }

    private static MemoryEntry entry(String work, long sequence) {
        return new MemoryEntry(new WorkId(work), sequence, MemoryId.PRIOR_QA, "qa", "Must charge in EUR.",
                Producer.agent("readiness"), Instant.parse("2026-11-23T12:00:00Z"), false);
    }
}
