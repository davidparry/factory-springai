package com.davidparry.factory.adapter.pass;

import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.embabel.agent.spi.ContextRepository;
import com.embabel.dice.proposition.Proposition;
import com.embabel.dice.proposition.PropositionRepository;

import com.davidparry.factory.adapter.llm.ModelProvider;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.RunRequest;
import com.davidparry.factory.domain.run.RunState;
import com.davidparry.factory.domain.run.RunStatus;
import com.davidparry.factory.domain.run.Runs;
import com.davidparry.factory.testsupport.ScriptedChatModel;
import com.davidparry.factory.testsupport.ScriptedModels;
import com.davidparry.scripted.ScriptedFactoryTest;

import static com.davidparry.factory.testsupport.PassReplies.application;
import static com.davidparry.factory.testsupport.PassReplies.DRAFT;
import static com.davidparry.factory.testsupport.PassReplies.NEEDS;
import static com.davidparry.factory.testsupport.PassReplies.PLAN;
import static com.davidparry.factory.testsupport.PassReplies.READY;
import static com.davidparry.factory.testsupport.PassReplies.REPORT;
import static com.davidparry.factory.testsupport.PassReplies.REQUIREMENTS;
import static com.davidparry.factory.testsupport.PassReplies.RISKS;
import static com.davidparry.factory.testsupport.PassReplies.technical;
import static com.davidparry.factory.testsupport.PassReplies.work;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * What a completed run leaves for the next one: a person's answers in each memory context the run
 * read, and its answers and verdict as long-term propositions the next run's readiness step reads.
 */
@ScriptedFactoryTest
class RunMemoryTest {

    static final String ANSWER = "Q: Which cards are accepted? A: Visa only.";

    @Autowired
    Runs runs;

    @Autowired
    ContextRepository contexts;

    @Autowired
    PropositionRepository propositions;

    @Autowired
    ScriptedModels.Scripts scripts;

    @AfterEach
    void forgetTheScripts() {
        this.scripts.reset();
    }

    @Test
    void aCompletedRunLeavesItsAnswersInItsContextsAndInLongTermMemory() {
        ContextId billing = new ContextId("billing-" + UUID.randomUUID());
        ContextId cards = new ContextId("cards-" + UUID.randomUUID());
        WorkId work = work();
        decision().respondsWith(NEEDS).respondsWith(READY).respondsWith(REPORT);
        design().respondsWith(DRAFT).respondsWith(RISKS).respondsWith(PLAN).respondsWith(technical());
        this.runs.start(RunRequest.of(work, billing, cards).at(application()), REQUIREMENTS);

        RunState done = this.runs.answer(work, ANSWER).state();

        assertThat(done.status()).isEqualTo(RunStatus.COMPLETED);
        assertThat(done.contexts()).containsExactly(billing.value(), cards.value());
        for (ContextId context : new ContextId[] { billing, cards }) {
            assertThat(this.contexts.findById(context.value()).getObjects())
                    .containsExactly(PriorAnswer.copied(context, ANSWER));
            assertThat(this.propositions.findByContextIdValue(context.value())).extracting(Proposition::getText)
                    .contains(ANSWER)
                    .anySatisfy(text -> assertThat(text).startsWith("Requirements " + work.value() + " were judged"));
        }
    }

    @Test
    void theNextRunOnAContextStartsWithWhatTheLastOneLearned() {
        ContextId billing = new ContextId("billing-" + UUID.randomUUID());
        WorkId first = work();
        decision().respondsWith(NEEDS).respondsWith(READY).respondsWith(REPORT);
        design().respondsWith(DRAFT).respondsWith(RISKS).respondsWith(PLAN).respondsWith(technical());
        this.runs.start(RunRequest.of(first, billing).at(application()), REQUIREMENTS);
        this.runs.answer(first, ANSWER);
        decision().respondsWith(READY).respondsWith(REPORT);
        design().respondsWith(DRAFT).respondsWith(RISKS).respondsWith(PLAN).respondsWith(technical());
        int before = decision().callCount();

        RunState next = this.runs.start(RunRequest.of(work(), billing).at(application()), REQUIREMENTS).state();

        assertThat(next.status()).isEqualTo(RunStatus.COMPLETED);
        assertThat(decision().recordedPrompts().get(before).getContents()).contains("Visa only.");
        assertThat(this.contexts.findById(billing.value()).getObjects()).as("an answer is copied once")
                .containsExactly(PriorAnswer.copied(billing, ANSWER));
    }

    @Test
    void aRunOnAContextNobodyHasWrittenStartsEmpty() {
        ContextId fresh = new ContextId("fresh-" + UUID.randomUUID());
        decision().respondsWith(READY).respondsWith(REPORT);
        design().respondsWith(DRAFT).respondsWith(RISKS).respondsWith(PLAN).respondsWith(technical());

        RunState done = this.runs.start(
                RunRequest.of(work(), new ContextId("first-" + UUID.randomUUID()), fresh).at(application()),
                REQUIREMENTS).state();

        assertThat(done.status()).isEqualTo(RunStatus.COMPLETED);
        assertThat(this.contexts.findById(fresh.value())).as("a run without answers writes no context").isNull();
    }

    private ScriptedChatModel decision() {
        return this.scripts.of(ModelProvider.OLLAMA);
    }

    private ScriptedChatModel design() {
        return this.scripts.of(ModelProvider.ANTHROPIC);
    }
}
