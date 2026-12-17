package com.davidparry.factory.domain.agent;

import java.time.Clock;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.domain.memory.SessionView;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.model.TokenEstimator;
import com.davidparry.factory.testsupport.JsonFixtures;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

class MemoryQueryTest {

    private static final WorkId WORK = new WorkId("w");

    private static final TokenEstimator CHARS = String::length;

    private final SessionView board = new SessionView(new InMemoryMemoryStore(Clock.systemUTC()),
            JsonFixtures.codec());

    /** A profile without rules has no revision to name, so an agent without a profile competes as it always did. */
    @Test
    void theProfileRevisionIsTheProfilesOnlyWhenItHasRules() {
        CompiledProfile profile = new CompiledProfile(List.of(
                new ProfileRule("cite", RuleKind.REQUIRED_PROCEDURE, "Cite every criterion.", null, null)));
        AgentPack pack = new AgentPack(AgentId.READINESS, ModelRole.DECISION, "You are the judge.", List.of(),
                List.of(), List.of(), List.of(), null, null, null, null, null, null, null, profile);
        AgentSpec<String, String> profiled = AgentSpec.compose(pack,
                AgentBinding.of(AgentId.READINESS, String.class, String.class, in -> in));

        assertThat(query(profiled).profileRevision()).isEqualTo(profile.revision());
        assertThat(query(probe()).profileRevision()).isNull();
    }

    @Test
    void aQueryWithoutContextsHasNone() {
        assertThat(new MemoryQuery(probe(), "task", WORK, 0, null, this.board, CHARS).contexts()).isEmpty();
    }

    @Test
    void aQueryNeedsItsPartsAndAHeadThatIsABoardSequence() {
        AgentSpec<String, String> spec = probe();

        assertThatNullPointerException().isThrownBy(() -> new MemoryQuery(null, "task", WORK, 0, null, this.board,
                CHARS)).withMessage("spec");
        assertThatNullPointerException().isThrownBy(() -> new MemoryQuery(spec, null, WORK, 0, null, this.board,
                CHARS)).withMessage("task");
        assertThatNullPointerException().isThrownBy(() -> new MemoryQuery(spec, "task", null, 0, null, this.board,
                CHARS)).withMessage("work");
        assertThatIllegalArgumentException().isThrownBy(() -> new MemoryQuery(spec, "task", WORK, -1, null,
                this.board, CHARS)).withMessage("A board head is a sequence, not -1");
        assertThatNullPointerException().isThrownBy(() -> new MemoryQuery(spec, "task", WORK, 0, null, null, CHARS))
                .withMessage("board");
        assertThatNullPointerException().isThrownBy(() -> new MemoryQuery(spec, "task", WORK, 0, null, this.board,
                null)).withMessage("estimator");
    }

    private MemoryQuery query(AgentSpec<?, ?> spec) {
        return new MemoryQuery(spec, "task", WORK, 0, List.of(), this.board, CHARS);
    }

    private static AgentSpec<String, String> probe() {
        return AgentSpec.of(new AgentId("probe"), String.class, String.class)
                .modelRole(ModelRole.DECISION)
                .systemPrompt("You are a probe.")
                .userMessage(input -> input)
                .build();
    }
}
