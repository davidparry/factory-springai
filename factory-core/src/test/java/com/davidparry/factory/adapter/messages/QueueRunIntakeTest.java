package com.davidparry.factory.adapter.messages;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import tools.jackson.databind.node.ObjectNode;

import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.IntakeMessage;
import com.davidparry.factory.testsupport.JsonFixtures;

import static org.assertj.core.api.Assertions.assertThat;

class QueueRunIntakeTest {

    private final List<String> bodies = new ArrayList<>();

    private final List<Integer> asked = new ArrayList<>();

    private final MessageQueue queue = new MessageQueue() {

        @Override
        public void send(String body) {
            QueueRunIntakeTest.this.bodies.add(body);
        }

        @Override
        public List<String> receive(int max) {
            QueueRunIntakeTest.this.asked.add(max);
            List<String> taken = List.copyOf(
                    QueueRunIntakeTest.this.bodies.subList(0, Math.min(max, QueueRunIntakeTest.this.bodies.size())));
            QueueRunIntakeTest.this.bodies.subList(0, taken.size()).clear();
            return taken;
        }
    };

    private final QueueRunIntake intake = new QueueRunIntake(this.queue, new IntakeCodec(JsonFixtures.MAPPER));

    /**
     * A message sent as {@link IntakeCodec} JSON comes back whole from the next poll, and a second
     * poll finds nothing.
     */
    @Test
    void aSentMessageIsPolledBackWhole() {
        IntakeMessage start = new IntakeMessage(new WorkId("REQ-1"), IntakeMessage.Kind.START, "Charge the card.",
                List.of("payments"));
        this.intake.send(start);

        assertThat(this.intake.poll(10)).containsExactly(start);
        assertThat(this.intake.poll(10)).isEmpty();
    }

    @Test
    void theBodyIsTheIntakePayloadAndNothingElse() {
        this.intake.send(new IntakeMessage(new WorkId("REQ-1"), IntakeMessage.Kind.ANSWER, "EUR.", List.of()));

        assertThat(JsonFixtures.MAPPER.readValue(this.bodies.getFirst(), Map.class))
            .containsOnlyKeys("work", "kind", "text", "contexts", "owner", "riskTier", "application", "publishTo");
    }

    @Test
    void aPayloadWithoutOwnerOrTierOrPublicationDecodes() {
        IntakeCodec codec = new IntakeCodec(JsonFixtures.MAPPER);
        IntakeMessage start = new IntakeMessage(new WorkId("REQ-1"), IntakeMessage.Kind.START, "Charge.",
                List.of("payments"));
        ObjectNode body = (ObjectNode) JsonFixtures.MAPPER.readTree(codec.encode(start));
        body.remove("owner");
        body.remove("riskTier");
        body.remove("publishTo");

        assertThat(codec.decode(JsonFixtures.MAPPER.writeValueAsString(body))).isEqualTo(start);
    }

    @Test
    void aPollAsksTheQueueForNoMoreThanItWants() {
        this.intake.poll(3);

        assertThat(this.asked).containsExactly(3);
    }

    @Test
    void malformedBodiesDoNotCostTheRestOfTheClaimedBatch() {
        IntakeMessage start = new IntakeMessage(new WorkId("REQ-1"), IntakeMessage.Kind.START, "Charge.",
                List.of("payments"));
        this.queue.send("not an intake message");
        this.queue.send("null");
        this.intake.send(start);

        assertThat(this.intake.poll(3)).containsExactly(start);
        assertThat(this.intake.poll(3)).isEmpty();
    }
}
