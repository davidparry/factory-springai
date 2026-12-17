package com.davidparry.factory.domain.run;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.WorkId;

import static org.assertj.core.api.Assertions.assertThat;

class RunRequestTest {

    private static final WorkId WORK = new WorkId("REQ-1");

    @Test
    void missingContextsAreNoneAndAMissingOwnerIsBlank() {
        RunRequest request = new RunRequest(WORK, null, null, null);

        assertThat(request.contexts()).isEmpty();
        assertThat(request.owner()).isEmpty();
        assertThat(request.application()).isEmpty();
        assertThat(new RunRequest(WORK, List.of(), "", null, null).application()).isEmpty();
    }

    @Test
    void theContextsAreCopiedAndTheOwnerTrimmed() {
        List<ContextId> contexts = new ArrayList<>(List.of(new ContextId("product:billing")));
        RunRequest request = new RunRequest(WORK, contexts, " Ada Lovelace ", RiskTier.HIGH);
        contexts.clear();

        assertThat(request.contexts()).containsExactly(new ContextId("product:billing"));
        assertThat(request.owner()).isEqualTo("Ada Lovelace");
    }

    @Test
    void aRequestThatNamesNoContextsToPublishToNamesNoneAndOneThatDoesKeepsACopy() {
        assertThat(RunRequest.of(WORK, new ContextId("product:billing")).publishTo()).isEmpty();
        assertThat(new RunRequest(WORK, List.of(), "", null, "", null).publishTo()).isEmpty();

        List<ContextId> publishTo = new ArrayList<>(List.of(new ContextId("project:ledger")));
        RunRequest request = new RunRequest(WORK, List.of(new ContextId("factory")), "", null, "", publishTo);
        publishTo.clear();

        assertThat(request.publishTo()).containsExactly(new ContextId("project:ledger"));
    }
}
