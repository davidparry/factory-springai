package com.davidparry.factory.adapter.longterm;

import java.io.IOException;

import org.junit.jupiter.api.Test;

import com.embabel.dice.projection.memory.DreamLoopOrchestrator;

import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.mockito.Mockito.mock;

class DreamLoopTest {

    @Test
    void aCycleThatFailsFailsWithWhatFailedIt() {
        DreamLoop loop = new DreamLoop(mock(DreamLoopOrchestrator.class, call -> {
            throw new IllegalStateException("the store is closed");
        }));

        assertThatIllegalStateException().isThrownBy(() -> loop.consolidate("billing"))
                .withMessage("the store is closed");
    }

    @Test
    void aCycleThatFailsWithACheckedExceptionNamesTheContext() {
        DreamLoop loop = new DreamLoop(mock(DreamLoopOrchestrator.class, call -> {
            throw new IOException("disk full");
        }));

        assertThatIllegalStateException().isThrownBy(() -> loop.consolidate("billing"))
                .withMessage("The dream loop failed on context 'billing'")
                .withCauseInstanceOf(IOException.class);
    }
}
