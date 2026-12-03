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
import com.davidparry.factory.adapter.events.BoardEventPublisher;
import com.davidparry.factory.observability.AppMeters;

import static com.davidparry.factory.contract.ContractNames.unique;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

/**
 * What every board-event publisher must do with an event: send it as {@link BoardEventCodec} JSON
 * keyed by its work, keep each work's order, and never fail or hold up the run that caused it,
 * counting each send as sent or failed. Which events a run produces, and whether they carry a
 * payload, is the publisher's own, tested in core. Each publisher's test extends this class and
 * supplies a publisher on a reachable backend, one on a backend that cannot be reached, and a
 * reader of what they send, through the three abstract methods.
 */
public abstract class BoardEventsContract {

    /** How long a test waits for published events to be read back. */
    protected static final Duration WAIT = Duration.ofSeconds(20);

    /** The longest an unreachable backend may hold up a run. */
    protected static final Duration SEND_LIMIT = Duration.ofSeconds(5);

    protected static final BoardEventCodec CODEC = new BoardEventCodec(JsonMapper.builder().build());

    private static final String REQUIREMENT = "Must charge in EUR.";

    /** A publisher on a reachable backend, counting into {@code registry}. */
    protected abstract BoardEventPublisher newPublisher(MeterRegistry registry);

    /** A publisher whose backend cannot be reached, counting into {@code registry}. */
    protected abstract BoardEventPublisher newUnreachablePublisher(MeterRegistry registry);

    /** Starts reading what publishers send; only events sent after this call need to arrive. */
    protected abstract EventReader openReader();

    /** A reader of published events, as the raw bodies a consumer receives. */
    public interface EventReader {

        /** Bodies that arrived since the last poll, possibly none; the tests poll again until {@code WAIT} passes. */
        List<String> poll();
    }

    @Test
    void anEventIsSentAsItsJson() {
        EventReader reader = openReader();
        MeterRegistry registry = new SimpleMeterRegistry();
        String work = unique("work");
        BoardEventPublisher publisher = newPublisher(registry);

        publisher.publish(event(work, 1, null));
        publisher.publish(event(work, 2, REQUIREMENT));

        assertThat(read(reader, work, 2)).map(CODEC::decode).containsExactly(event(work, 1, null),
                event(work, 2, REQUIREMENT));
        assertThat(sent(registry, "sent")).isEqualTo(2);
    }

    @Test
    void aWorksEventsArriveInTheOrderTheyWereSent() {
        EventReader reader = openReader();
        BoardEventPublisher publisher = newPublisher(new SimpleMeterRegistry());
        String work = unique("work");

        IntStream.rangeClosed(1, 6).forEach(sequence -> publisher.publish(event(work, sequence, null)));

        assertThat(read(reader, work, 6)).map(CODEC::decode)
            .extracting(BoardEvent::sequence)
            .containsExactly(1L, 2L, 3L, 4L, 5L, 6L);
    }

    @Test
    void anUnreachableBackendNeitherFailsNorHoldsUpTheRun() {
        MeterRegistry registry = new SimpleMeterRegistry();
        BoardEventPublisher publisher = newUnreachablePublisher(registry);

        long started = System.nanoTime();
        assertThatCode(() -> publisher.publish(event(unique("work"), 1, REQUIREMENT))).doesNotThrowAnyException();

        assertThat(Duration.ofNanos(System.nanoTime() - started)).isLessThan(SEND_LIMIT);
        assertThat(sent(registry, "failed")).isEqualTo(1);
    }

    protected static BoardEvent event(String work, long sequence, String payload) {
        return new BoardEvent(BoardEvent.Kind.APPENDED, work, sequence, "it", "RequirementsDocument",
                "action:readiness", Instant.parse("2026-11-23T12:00:00Z").plusSeconds(sequence), payload);
    }

    /** Reads until {@code count} events of {@code work} have arrived or {@link #WAIT} has passed. */
    private static List<String> read(EventReader reader, String work, int count) {
        List<String> bodies = new ArrayList<>();
        long deadline = System.nanoTime() + WAIT.toNanos();
        while (bodies.size() < count && System.nanoTime() < deadline) {
            reader.poll().stream().filter(body -> CODEC.decode(body).work().equals(work)).forEach(bodies::add);
        }
        return bodies;
    }

    private static double sent(MeterRegistry registry, String outcome) {
        return registry.find(AppMeters.MEMORY_EVENT).tag("outcome", outcome).counters().stream()
            .mapToDouble(counter -> counter.count())
            .sum();
    }
}
