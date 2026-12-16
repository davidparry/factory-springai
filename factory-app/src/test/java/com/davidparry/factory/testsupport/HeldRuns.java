package com.davidparry.factory.testsupport;

import java.time.Duration;
import java.util.Optional;
import java.util.function.Supplier;

import org.springframework.ai.retry.NonTransientAiException;

import com.davidparry.factory.adapter.human.MemoryInbox;
import com.davidparry.factory.adapter.llm.ModelProvider;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.RunRequest;
import com.davidparry.factory.domain.run.RunState;
import com.davidparry.factory.domain.run.RunStatus;
import com.davidparry.factory.domain.run.Runs;

import static com.davidparry.factory.testsupport.PassReplies.application;
import static com.davidparry.factory.testsupport.PassReplies.READY;
import static com.davidparry.factory.testsupport.PassReplies.REQUIREMENTS;
import static com.davidparry.factory.testsupport.PassReplies.work;
import static org.assertj.core.api.Assertions.assertThat;

/** Starts runs that {@link DesignFailureRules} holds for a person, and finds the links the team got. */
public final class HeldRuns {

    private final Runs runs;

    private final ScriptedModels.Scripts scripts;

    private final MemoryInbox.Deliveries deliveries;

    HeldRuns(Runs runs, ScriptedModels.Scripts scripts, MemoryInbox.Deliveries deliveries) {
        this.runs = runs;
        this.scripts = scripts;
        this.deliveries = deliveries;
    }

    /** Starts a run whose design step fails for good, which the failure rule holds for a person. */
    public WorkId waiting() {
        decision().respondsWith(READY);
        design().fails(new NonTransientAiException("401 - unauthorized"));
        WorkId work = work();

        RunState state = this.runs.start(RunRequest.of(work).at(application()), REQUIREMENTS).state();

        assertThat(state.status()).isEqualTo(RunStatus.WAITING);
        assertThat(state.reason()).isEqualTo("awaiting-decision");
        return work;
    }

    /** The token of the link the team's inbox got for the request {@code work} waits on. */
    public String token(WorkId work) {
        String link = eventually(() -> this.deliveries.link(work));
        return link.substring(link.indexOf('#') + 1);
    }

    /** The scripted decision model. */
    public ScriptedChatModel decision() {
        return this.scripts.of(ModelProvider.OLLAMA);
    }

    /** The scripted design model. */
    public ScriptedChatModel design() {
        return this.scripts.of(ModelProvider.ANTHROPIC);
    }

    /** Waits up to ten seconds for {@code probe} to find something, as notices are sent off the run's thread. */
    public static <T> T eventually(Supplier<Optional<T>> probe) {
        long deadline = System.nanoTime() + Duration.ofSeconds(10).toNanos();
        while (System.nanoTime() < deadline) {
            Optional<T> found = probe.get();
            if (found.isPresent()) {
                return found.get();
            }
            Thread.onSpinWait();
        }
        throw new AssertionError("Nothing turned up within 10s");
    }
}
