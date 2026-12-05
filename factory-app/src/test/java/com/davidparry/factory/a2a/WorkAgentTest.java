package com.davidparry.factory.a2a;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.run.RunStatus;

import static org.assertj.core.api.Assertions.assertThat;

class WorkAgentTest {

    @Test
    void aRunThatEndedNamesItsWorkStatusAndAnyReasonWithoutAStackTrace() {
        WorkAgent.RunEnded stopped = new WorkAgent.RunEnded(
                new WorkAgent.Pass("REQ-1", RunStatus.TERMINATED, "kill-switch"));
        WorkAgent.RunEnded failed = new WorkAgent.RunEnded(new WorkAgent.Pass("REQ-2", RunStatus.FAILED, null));

        assertThat(stopped).hasMessage("Run REQ-1 ended terminated (kill-switch)");
        assertThat(failed).hasMessage("Run REQ-2 ended failed");
        assertThat(failed.getStackTrace()).isEmpty();
    }
}
