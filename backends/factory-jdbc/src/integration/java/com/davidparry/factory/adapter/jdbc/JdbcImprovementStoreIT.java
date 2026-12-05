package com.davidparry.factory.adapter.jdbc;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.contract.ImprovementStoreContract;
import com.davidparry.factory.domain.improvement.ChangeKind;
import com.davidparry.factory.domain.improvement.FileEdit;
import com.davidparry.factory.domain.improvement.ImprovementStore;
import com.davidparry.factory.domain.improvement.Judgment;
import com.davidparry.factory.domain.improvement.Verdict;
import com.davidparry.factory.domain.memory.WorkId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/** The improvement contract against Postgres. */
class JdbcImprovementStoreIT extends ImprovementStoreContract {

    @Override
    protected ImprovementStore newStore() {
        return JdbcMemoryDatabase.improvementStore();
    }

    @Override
    protected ImprovementStore anotherStore() {
        return JdbcMemoryDatabase.anotherImprovementStore();
    }

    @Test
    void anEditWhosePathHoldsATabOrALineBreakIsRefusedAndTheEarlierJudgmentStays() {
        ImprovementStore store = newStore();
        var pass = store.open(new WorkId("billing"), NOON);
        store.saveJudgment(pass, edit("agents/readiness/system.md"));

        assertThatIllegalArgumentException().isThrownBy(() -> store.saveJudgment(pass, edit("agents/readiness\tsystem.md")))
                .withMessage("A file edit's path cannot hold a tab or a line break");
        assertThatIllegalArgumentException().isThrownBy(() -> store.saveJudgment(pass, edit("agents/readiness\nsystem.md")));
        assertThat(store.judgments(pass)).singleElement().satisfies(judgment -> assertThat(judgment.edits())
                .containsExactly(new FileEdit("agents/readiness/system.md", "ask one question\n")));
    }

    private static Judgment edit(String path) {
        return new Judgment("readiness", Verdict.PARTIAL, ChangeKind.INSTRUCTION, "ask one question",
                List.of(new FileEdit(path, "ask one question\n")), null);
    }
}
