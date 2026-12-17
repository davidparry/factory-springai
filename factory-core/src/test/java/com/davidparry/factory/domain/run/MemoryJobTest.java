package com.davidparry.factory.domain.run;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

class MemoryJobTest {

    @Test
    void onlyARunThatEndedLeavesAJobAndItCannotEndBeforeTheEpoch() {
        assertThatIllegalArgumentException().isThrownBy(() -> new MemoryJob(RunStatus.WAITING, List.of(), 0))
                .withMessageContaining("ended");
        assertThatIllegalArgumentException().isThrownBy(() -> new MemoryJob(RunStatus.FAILED, List.of(), -1))
                .withMessageContaining("epoch");
        assertThatNullPointerException().isThrownBy(() -> new MemoryJob(null, List.of(), 0));
    }

    @Test
    void aJobKeepsACopyOfWhereItsRunPublishesAndNoneMeansNone() {
        List<String> publishTo = new ArrayList<>(List.of("product:billing"));
        MemoryJob job = new MemoryJob(RunStatus.ESCALATED, publishTo, 5);
        publishTo.clear();

        assertThat(job.publishTo()).containsExactly("product:billing");
        assertThat(new MemoryJob(RunStatus.TERMINATED, null, 0).publishTo()).isEmpty();
    }

    @Test
    void aDoneMarkerNamesAJobAndSaysWhetherItWasDoneOrGivenUp() {
        assertThat(new MemoryJobDone(3, null, 0).succeeded()).isTrue();
        assertThat(new MemoryJobDone(3, "store down", 0).succeeded()).isFalse();
        assertThatIllegalArgumentException().isThrownBy(() -> new MemoryJobDone(0, null, 0))
                .withMessageContaining("sequence");
        assertThatIllegalArgumentException().isThrownBy(() -> new MemoryJobDone(1, null, -1))
                .withMessageContaining("epoch");
    }
}
