package com.davidparry.factory.domain.agent;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.domain.agent.OutputGuard.Checked;
import com.davidparry.factory.domain.memory.BoardView;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.testsupport.JsonFixtures;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OutputGuardTest {

    private final BoardView board = new BoardView(new InMemoryMemoryStore(Clock.systemUTC()), JsonFixtures.codec(),
            new WorkId("work-1"));

    @Test
    void aGuardThatOnlyVerifiesNamesNoCorrection() {
        OutputGuard<String> trimmed = String::strip;

        assertThat(trimmed.verify(" ready ", this.board)).isEqualTo("ready");
        assertThat(trimmed.check(" ready ", this.board)).isEqualTo(new Checked<>("ready", List.of()));
    }

    @Test
    void theNoneGuardKeepsEveryOutputAndEnforcesNoCheck() {
        assertThat(OutputGuard.<String>none().check("ready", this.board)).isEqualTo(new Checked<>("ready", List.of()));
        assertThat(OutputGuard.none().checks()).isEmpty();
    }

    @Test
    void aCheckHoldsAnOutputAndACopyOfItsCorrections() {
        List<ReasonCode> corrections = new ArrayList<>(List.of(ReasonCode.READY_WITHOUT_CITATION));
        Checked<String> checked = new Checked<>("ready", corrections);
        corrections.add(ReasonCode.CONTRADICTORY_CRITERIA);

        assertThat(checked.corrections()).containsExactly(ReasonCode.READY_WITHOUT_CITATION);
        assertThatThrownBy(() -> new Checked<>(null, List.of())).isInstanceOf(NullPointerException.class)
                .hasMessage("output");
    }
}
