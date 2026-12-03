package com.davidparry.factory.adapter.events;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

import com.embabel.agent.api.event.ActionExecutionResultEvent;
import com.embabel.agent.api.event.ActionExecutionStartEvent;
import com.embabel.agent.api.event.AgentProcessCompletedEvent;
import com.embabel.agent.api.event.ObjectAddedEvent;
import com.embabel.agent.api.event.ObjectBoundEvent;
import com.embabel.agent.core.Action;
import com.embabel.agent.core.ActionStatus;
import com.embabel.agent.core.ActionStatusCode;
import com.embabel.agent.core.Agent;
import com.embabel.agent.core.AgentProcess;

import com.davidparry.factory.adapter.pass.FactoryPass;
import com.davidparry.factory.adapter.pass.PriorAnswer;
import com.davidparry.factory.observability.AppMeters;
import com.davidparry.factory.testsupport.JsonFixtures;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class BoardEventPublisherTest {

    private static final BoardEventCodec CODEC = new BoardEventCodec(JsonFixtures.MAPPER);

    private final SimpleMeterRegistry registry = new SimpleMeterRegistry();

    private final List<Map.Entry<String, String>> sent = new ArrayList<>();

    private final PriorAnswer answer = PriorAnswer.person("Q: Currency? A: EUR.");

    @Test
    void anObjectAddedOutsideAnActionIsSentUnderItsWorkAsTheRuns() {
        AgentProcess process = process(FactoryPass.NAME, "REQ-1", List.of("requirements", this.answer));

        publisher(false).onProcessEvent(new ObjectAddedEvent(process, this.answer));

        assertThat(this.sent).extracting(Map.Entry::getKey).containsExactly("REQ-1");
        BoardEvent event = CODEC.decode(this.sent.getFirst().getValue());
        assertThat(event.kind()).isEqualTo(BoardEvent.Kind.APPENDED);
        assertThat(event.work()).isEqualTo("REQ-1");
        assertThat(event.sequence()).isEqualTo(2);
        assertThat(event.slice()).isEqualTo(BoardEventPublisher.IT);
        assertThat(event.type()).isEqualTo("PriorAnswer");
        assertThat(event.producer()).isEqualTo(BoardEventPublisher.RUN);
        assertThat(event.payload()).isNull();
        assertThat(count("sent")).isEqualTo(1);
    }

    @Test
    void anObjectAddedDuringAnActionNamesTheActionAndABoundOneItsName() {
        AgentProcess process = process(FactoryPass.NAME, "REQ-1", List.of(this.answer));
        Action design = mock(Action.class);
        when(design.getName()).thenReturn("design");
        BoardEventPublisher publisher = publisher(true);

        publisher.onProcessEvent(new ActionExecutionStartEvent(process, design));
        publisher.onProcessEvent(new ObjectBoundEvent(process, "draft", this.answer));
        publisher.onProcessEvent(new ActionExecutionResultEvent(process, design,
                new ActionStatus(Duration.ofMillis(5), ActionStatusCode.SUCCEEDED), Duration.ofMillis(5)));
        publisher.onProcessEvent(new ObjectAddedEvent(process, this.answer));

        BoardEvent bound = CODEC.decode(this.sent.get(0).getValue());
        assertThat(bound.slice()).isEqualTo("draft");
        assertThat(bound.producer()).isEqualTo("action:design");
        assertThat(bound.payload()).contains("EUR");
        assertThat(CODEC.decode(this.sent.get(1).getValue()).producer()).isEqualTo(BoardEventPublisher.RUN);
    }

    @Test
    void anotherAgentsProcessesAndOtherEventsAreNotSent() {
        BoardEventPublisher publisher = publisher(true);

        publisher.onProcessEvent(new ObjectAddedEvent(process("improver", "REQ-1", List.of(this.answer)), this.answer));
        publisher.onProcessEvent(new AgentProcessCompletedEvent(process(FactoryPass.NAME, "REQ-1", List.of())));

        assertThat(this.sent).isEmpty();
    }

    @Test
    void anObjectThatDoesNotWriteAsJsonIsSentWithoutItsPayload() {
        Object unwritable = new Unwritable();
        AgentProcess process = process(FactoryPass.NAME, "REQ-1", List.of(unwritable));

        publisher(true).onProcessEvent(new ObjectAddedEvent(process, unwritable));

        assertThat(CODEC.decode(this.sent.getFirst().getValue()).payload()).isNull();
    }

    @Test
    void aFailedSendIsCountedAndTheRestStillGo() {
        BoardEventPublisher flaky = new BoardEventPublisher("kafka", CODEC, false, this.registry, JsonFixtures.MAPPER) {

            @Override
            protected void send(String key, String body) {
                if ("REQ-1".equals(key)) {
                    throw new IllegalStateException("broker down");
                }
                BoardEventPublisherTest.this.sent.add(Map.entry(key, body));
            }
        };

        assertThatCode(() -> {
            flaky.onProcessEvent(new ObjectAddedEvent(process(FactoryPass.NAME, "REQ-1", List.of()), this.answer));
            flaky.onProcessEvent(new ObjectAddedEvent(process(FactoryPass.NAME, "REQ-2", List.of()), this.answer));
        }).doesNotThrowAnyException();
        assertThat(this.sent).hasSize(1);
        assertThat(count("failed")).isEqualTo(1);
        assertThat(count("sent")).isEqualTo(1);
    }

    private BoardEventPublisher publisher(boolean includePayload) {
        return new BoardEventPublisher("kafka", CODEC, includePayload, this.registry, JsonFixtures.MAPPER) {

            @Override
            protected void send(String key, String body) {
                BoardEventPublisherTest.this.sent.add(Map.entry(key, body));
            }
        };
    }

    private double count(String outcome) {
        return this.registry.counter(AppMeters.MEMORY_EVENT, "backend", "kafka", "outcome", outcome).count();
    }

    public static final class Unwritable {

        public String getText() {
            throw new IllegalStateException("cannot be read");
        }
    }

    static AgentProcess process(String agentName, String id, List<Object> objects) {
        Agent agent = mock(Agent.class);
        when(agent.getName()).thenReturn(agentName);
        AgentProcess process = mock(AgentProcess.class);
        when(process.getAgent()).thenReturn(agent);
        when(process.getId()).thenReturn(id);
        when(process.getObjects()).thenReturn(objects);
        return process;
    }
}
