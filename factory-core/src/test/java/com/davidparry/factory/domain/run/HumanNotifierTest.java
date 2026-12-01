package com.davidparry.factory.domain.run;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.memory.WorkId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;

class HumanNotifierTest {

    @Test
    void theNotifierThatTellsNobodyTakesEveryNoticeAndNeverPutsTheLinkOnTheStatusTopic() {
        HumanNotifier none = HumanNotifier.none();
        HumanNotice notice = new HumanNotice(new WorkId("REQ-7"), "request-1", "review", "design.components",
                "design.components#1", "always", "", 1_000, new WorkId("human-link-hash-1"), "", "", List.of());

        assertThatNoException().isThrownBy(() -> {
            none.opened(notice);
            none.decided(notice);
        });
        assertThat(none.onStatusTopic(List.of("bus"))).isFalse();
    }
}
