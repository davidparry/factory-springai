package com.davidparry.factory.domain.improvement;

import java.util.List;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class JudgmentTest {

    @Test
    void aJudgmentNamesTheAgentItJudgesAndWhatShouldChange() {
        assertThatIllegalArgumentException().isThrownBy(() -> Judgment.instruction(null, Verdict.MISSED, "cite AC-1"))
                .withMessage("A judgment needs the agent it judges");
        assertThatIllegalArgumentException().isThrownBy(() -> Judgment.instruction(" ", Verdict.MISSED, "cite AC-1"))
                .withMessage("A judgment needs the agent it judges");
        assertThatIllegalArgumentException().isThrownBy(() -> Judgment.instruction("readiness", Verdict.MISSED, null))
                .withMessage("A judgment needs its suggestion");
        assertThatIllegalArgumentException().isThrownBy(() -> Judgment.instruction("readiness", Verdict.MISSED, " "))
                .withMessage("A judgment needs its suggestion");
    }

    @Test
    void aBlankNoteBranchOrDiffIsNoneAndAFilledOneIsKept() {
        Judgment judgment = new Judgment("readiness", Verdict.PARTIAL, ChangeKind.PACK, "cite AC-1", null, null, " ",
                "", null);

        assertThat(judgment.edits()).isEmpty();
        assertThat(judgment.publishNote()).isNull();
        assertThat(judgment.branch()).isNull();
        assertThat(judgment.diff()).isNull();
        assertThat(judgment.withLocal("improve/readiness", "+cite").withPublish(null, "no token"))
                .extracting(Judgment::branch, Judgment::diff, Judgment::publishNote)
                .containsExactly("improve/readiness", "+cite", "no token");
        assertThat(new Judgment("readiness", Verdict.MET, ChangeKind.NONE, "keep it", List.of(), null).publishNote())
                .isNull();
    }
}
