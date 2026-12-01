package com.davidparry.factory.contract;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import com.davidparry.factory.adapter.events.BoardEvent;
import com.davidparry.factory.adapter.events.BoardEventCodec;
import com.davidparry.factory.domain.memory.MemoryEntry;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryListener;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.observability.AppMeters;

import static com.davidparry.factory.contract.ContractNames.unique;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

/**
 * What every board-event publisher must do: events are {@link BoardEventCodec} JSON keyed by work,
 * leave the payload out unless asked and always for a hidden entry, keep each work's order, and
 * never fail or hold up the write that caused them, counting each send as sent or failed. Each
 * publisher's test extends this class and supplies a publisher on a reachable backend, one on a
 * backend that cannot be reached, and a reader of what they send, through the three abstract methods.
 */
public abstract class BoardEventsContract {

    /** How long a test waits for published events to be read back. */
    protected static final Duration WAIT = Duration.ofSeconds(20);

    /** The longest an unreachable backend may hold up a write. */
    protected static final Duration SEND_LIMIT = Duration.ofSeconds(5);

    protected static final BoardEventCodec CODEC = new BoardEventCodec(JsonMapper.builder().build());

    private static final String REQUIREMENT = "Must charge in EUR.";

    /** A publisher on a reachable backend, counting into {@code registry}. */
    protected abstract MemoryListener newPublisher(boolean includePayload, MeterRegistry registry);

    /** A publisher whose backend cannot be reached, counting into {@code registry}. */
    protected abstract MemoryListener newUnreachablePublisher(MeterRegistry registry);

    /** Starts reading what publishers send; only events sent after this call need to arrive. */
    protected abstract EventReader openReader();

    /** A reader of published events, as the raw bodies a consumer receives. */
    public interface EventReader {

        /** Bodies that arrived since the last poll, possibly none; the tests poll again until {@code WAIT} passes. */
        List<String> poll();
    }

    @Test
    void appendedEntriesArePublishedWithoutTheirPayload() {
        EventReader reader = openReader();
        MeterRegistry registry = new SimpleMeterRegistry();
        WorkId work = new WorkId(unique("work"));

        newPublisher(false, registry).onAppended(List.of(entry(work, 1), entry(work, 2)));

        List<String> bodies = read(reader, work, 2);
        assertThat(bodies).noneMatch(body -> body.contains(REQUIREMENT));
        assertThat(bodies).map(CODEC::decode).containsExactly(
                new BoardEvent(BoardEvent.Kind.APPENDED, work.value(), 1, "prior-qa", "qa", "agent:readiness",
                        entry(work, 1).recordedAt(), null),
                new BoardEvent(BoardEvent.Kind.APPENDED, work.value(), 2, "prior-qa", "qa", "agent:readiness",
                        entry(work, 2).recordedAt(), null));
        assertThat(sent(registry, "sent")).isEqualTo(2);
    }

    @Test
    void thePayloadIsSentOnlyWhenAskedFor() {
        EventReader reader = openReader();
        WorkId work = new WorkId(unique("work"));

        newPublisher(true, new SimpleMeterRegistry()).onAppended(List.of(entry(work, 1)));

        assertThat(read(reader, work, 1)).map(CODEC::decode)
            .singleElement()
            .extracting(BoardEvent::payload)
            .isEqualTo(REQUIREMENT);
    }

    @Test
    void aHiddenEntryIsPublishedWithoutAPayload() {
        EventReader reader = openReader();
        WorkId work = new WorkId(unique("work"));

        newPublisher(true, new SimpleMeterRegistry()).onHidden(entry(work, 3).asHidden());

        assertThat(read(reader, work, 1)).map(CODEC::decode).singleElement().satisfies(event -> {
            assertThat(event.kind()).isEqualTo(BoardEvent.Kind.HIDDEN);
            assertThat(event.sequence()).isEqualTo(3);
            assertThat(event.payload()).isNull();
        });
    }

    @Test
    void aWorksEventsArriveInTheOrderTheyWereWritten() {
        EventReader reader = openReader();
        MemoryListener publisher = newPublisher(false, new SimpleMeterRegistry());
        WorkId work = new WorkId(unique("work"));

        IntStream.rangeClosed(1, 6).forEach(sequence -> publisher.onAppended(List.of(entry(work, sequence))));

        assertThat(read(reader, work, 6)).map(CODEC::decode)
            .extracting(BoardEvent::sequence)
            .containsExactly(1L, 2L, 3L, 4L, 5L, 6L);
    }

    @Test
    void anUnreachableBackendNeitherFailsNorHoldsUpTheWrite() {
        MeterRegistry registry = new SimpleMeterRegistry();
        MemoryListener publisher = newUnreachablePublisher(registry);
        WorkId work = new WorkId(unique("work"));

        long started = System.nanoTime();
        assertThatCode(() -> publisher.onAppended(List.of(entry(work, 1)))).doesNotThrowAnyException();

        assertThat(Duration.ofNanos(System.nanoTime() - started)).isLessThan(SEND_LIMIT);
        assertThat(sent(registry, "failed")).isEqualTo(1);
    }

    protected static MemoryEntry entry(WorkId work, long sequence) {
        return new MemoryEntry(work, sequence, MemoryId.PRIOR_QA, "qa", REQUIREMENT, Producer.agent("readiness"),
                Instant.parse("2026-11-23T12:00:00Z").plusSeconds(sequence), false);
    }

    /** Reads until {@code count} events of {@code work} have arrived or {@link #WAIT} has passed. */
    private static List<String> read(EventReader reader, WorkId work, int count) {
        List<String> bodies = new ArrayList<>();
        long deadline = System.nanoTime() + WAIT.toNanos();
        while (bodies.size() < count && System.nanoTime() < deadline) {
            reader.poll().stream().filter(body -> CODEC.decode(body).work().equals(work.value())).forEach(bodies::add);
        }
        return bodies;
    }

    private static double sent(MeterRegistry registry, String outcome) {
        return registry.find(AppMeters.MEMORY_EVENT).tag("outcome", outcome).counters().stream()
            .mapToDouble(counter -> counter.count())
            .sum();
    }
}
