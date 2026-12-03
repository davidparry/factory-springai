package com.davidparry.factory.adapter.improvement;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.improvement.LocalChanges.Prepared;
import com.davidparry.factory.domain.improvement.ChangeKind;
import com.davidparry.factory.domain.improvement.FileEdit;
import com.davidparry.factory.domain.improvement.Judgment;
import com.davidparry.factory.domain.improvement.TurnKind;
import com.davidparry.factory.domain.improvement.Verdict;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.RunStatus;

import static org.assertj.core.api.Assertions.assertThat;

/** Judgments stored before local branches existed gain a branch and the remote warning. */
class LocalChangeBackfillTest {

    @Test
    void anExistingJudgmentGainsABranchAndTheRemoteWarning() {
        InMemoryImprovementStore store = new InMemoryImprovementStore();
        var pass = store.open(new WorkId("billing"), Instant.parse("2026-11-23T12:00:00Z"));
        store.finish(pass, RunStatus.FAILED, "tokens=1");
        store.saveJudgment(pass, new Judgment("design.components", Verdict.MISSED, ChangeKind.PACK, "cite real ids",
                List.of(new FileEdit("factory-core/src/main/resources/prompts/design-components.jinja", "only real ids")), null,
                "git publishing is off"));
        store.saveJudgment(pass, new Judgment("readiness", Verdict.PARTIAL, ChangeKind.INSTRUCTION, "ask one question",
                List.of(new FileEdit("factory-core/src/main/resources/prompts/readiness.jinja", "ask")), null));
        int turns = store.turns(pass).size();

        new LocalChangeBackfill(store, new LocalChanges() {

            @Override
            public Prepared prepare(String work, String agent, List<FileEdit> edits) {
                return new Prepared("improve/" + work + "/" + agent, "diff " + agent, null);
            }

            @Override
            public String preview(List<FileEdit> edits) {
                return "preview " + edits.getFirst().path();
            }
        }).fill();

        assertThat(store.turns(pass)).hasSize(turns);
        assertThat(store.turns(pass)).filteredOn(turn -> turn.kind() == TurnKind.JUDGMENT).hasSize(2);
        assertThat(store.judgments(pass)).satisfiesExactly(pack -> {
            assertThat(pack.agent()).isEqualTo("design.components");
            assertThat(pack.publishNote()).isEqualTo(GitHubChangePublisher.GIT_OFF);
            assertThat(pack.branch()).isEqualTo("improve/billing/design.components");
            assertThat(pack.diff()).isEqualTo("diff design.components");
        }, instruction -> {
            assertThat(instruction.branch()).isNull();
            assertThat(instruction.diff()).isEqualTo("preview factory-core/src/main/resources/prompts/readiness.jinja");
            assertThat(instruction.publishNote()).isNull();
        });
    }
}
