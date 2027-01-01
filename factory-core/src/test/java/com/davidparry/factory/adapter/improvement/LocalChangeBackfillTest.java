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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

/** Judgments stored before local branches existed gain a branch and the remote warning. */
class LocalChangeBackfillTest {

    @Test
    void anExistingJudgmentGainsABranchAndTheRemoteWarning() {
        InMemoryImprovementStore store = new InMemoryImprovementStore();
        var pass = store.open(new WorkId("billing"), Instant.parse("2026-11-23T12:00:00Z"));
        store.finish(pass, RunStatus.FAILED, "tokens=1");
        store.saveJudgment(pass, new Judgment("design.components", Verdict.MISSED, ChangeKind.PACK, "cite real ids",
                List.of(new FileEdit("factory-core/src/main/resources/agents/design-components/system.md",
                        "only real ids")), null,
                "git publishing is off"));
        store.saveJudgment(pass, new Judgment("readiness", Verdict.PARTIAL, ChangeKind.INSTRUCTION, "ask one question",
                List.of(new FileEdit("agents/design-components/system.md", "ask")), null));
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
            assertThat(instruction.diff()).isEqualTo("preview agents/design-components/system.md");
            assertThat(instruction.publishNote()).isNull();
        });
    }

    @Test
    void aFilledJudgmentIsLeftAloneAndOneThatFailsLeavesTheRestToBeFilled() {
        InMemoryImprovementStore store = spy(new InMemoryImprovementStore());
        var pass = store.open(new WorkId("billing"), Instant.parse("2026-11-23T12:00:00Z"));
        store.finish(pass, RunStatus.FAILED, "tokens=1");
        Judgment filled = new Judgment("design.components", Verdict.MISSED, ChangeKind.PACK, "cite real ids",
                List.of(new FileEdit("agents/design-components/system.md", "only real ids")), null)
                .withLocal("improve/billing/design-components", "diff design.components");
        Judgment failing = new Judgment("design.risks", Verdict.MISSED, ChangeKind.PACK, "ask one question",
                List.of(new FileEdit("factory-core/src/main/resources/agents/design.risks/system.md", "ask")),
                null);
        Judgment noFiles = new Judgment("design.flows", Verdict.MISSED, ChangeKind.CODE, "split the flow", List.of(),
                null);
        Judgment branchOnly = new Judgment("design.technical", Verdict.MISSED, ChangeKind.PACK, "name the routes",
                List.of(new FileEdit("factory-core/src/main/resources/agents/design.technical/system.md", "routes")),
                null);
        for (Judgment judgment : List.of(filled, failing, noFiles, branchOnly)) {
            store.saveJudgment(pass, judgment);
        }

        new LocalChangeBackfill(store, new LocalChanges() {

            @Override
            public Prepared prepare(String work, String agent, List<FileEdit> edits) {
                if (agent.equals("design.risks") && edits.getFirst().content().equals("ask")) {
                    throw new IllegalStateException("git down");
                }
                return new Prepared("improve/" + work + "/" + agent, null, null);
            }

            @Override
            public String preview(List<FileEdit> edits) {
                return "preview " + edits.getFirst().path();
            }
        }).fill();

        verify(store, times(1)).replaceJudgment(eq(pass), any());
        assertThat(store.judgments(pass)).satisfiesExactly(
                judgment -> assertThat(judgment).isEqualTo(filled),
                judgment -> assertThat(judgment).isEqualTo(failing),
                judgment -> assertThat(judgment).isEqualTo(noFiles),
                judgment -> {
                    assertThat(judgment.branch()).isEqualTo("improve/billing/design.technical");
                    assertThat(judgment.diff()).as("the branch gave none")
                            .isEqualTo("preview factory-core/src/main/resources/agents/design.technical/system.md");
                });
    }
}
