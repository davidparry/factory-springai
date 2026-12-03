package com.davidparry.factory.adapter.pass;

import org.junit.jupiter.api.Test;

import com.embabel.agent.api.common.OperationContext;
import com.embabel.agent.api.common.PromptRunner;
import com.embabel.agent.core.AgentProcess;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

/** What a pass runs on when no long-term memory is configured and a step's models do not say which is free. */
class StepFallbacksTest {

    @Test
    void withoutLongTermMemoryAPromptRunsAsItIs() {
        PromptRunner runner = mock(PromptRunner.class);
        OperationContext context = mock(OperationContext.class);

        assertThat(StepMemory.none().remember(runner, null, context)).isSameAs(runner);
        verifyNoInteractions(runner, context);
    }

    @Test
    void withoutLongTermMemoryARunLeavesNothing() {
        AgentProcess process = mock(AgentProcess.class);

        assertThatNoException().isThrownBy(() -> RunLearning.none().learned(process));
        verifyNoInteractions(process);
    }

    @Test
    void modelsThatDoNotSayWhichIsFreeNameNone() {
        StepModels models = (context, pack) -> mock(PromptRunner.class);

        assertThat(models.available(null)).isEmpty();
    }
}
