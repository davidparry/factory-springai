package com.davidparry.factory.adapter.messages;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.IntakeMessage;

import static org.assertj.core.api.Assertions.assertThat;

class InMemoryRunIntakeTest {

    @Test
    void sendThenPollReturnsEachMessageOnce() {
        InMemoryRunIntake intake = new InMemoryRunIntake();
        IntakeMessage first = new IntakeMessage(new WorkId("REQ-1"), IntakeMessage.Kind.START, "Charge the card.",
                List.of());
        IntakeMessage second = new IntakeMessage(new WorkId("REQ-1"), IntakeMessage.Kind.ANSWER, "EUR.", List.of());
        intake.send(first);
        intake.send(second);

        assertThat(intake.poll(1)).containsExactly(first);
        assertThat(intake.poll(10)).containsExactly(second);
        assertThat(intake.poll(1)).isEmpty();
    }
}
