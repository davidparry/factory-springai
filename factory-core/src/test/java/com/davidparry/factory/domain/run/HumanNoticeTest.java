package com.davidparry.factory.domain.run;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.memory.WorkId;

import static org.assertj.core.api.Assertions.assertThat;

class HumanNoticeTest {

    private static final WorkId WORK = new WorkId("REQ-7");

    private static final WorkId LINK_WORK = new WorkId("human-link-hash-1");

    @Test
    void aNoticeWithoutAnOutcomeIsOpenedAndItsStringLeavesOutTheLink() {
        HumanNotice notice = new HumanNotice(WORK, "request-1", "review", "design.components", "design.components#1",
                "always", null, 1_000, LINK_WORK, "https://hitl.example.test/r#token-1", null, null);

        assertThat(notice.event()).isEqualTo("opened");
        assertThat(notice.title()).isEmpty();
        assertThat(notice.outcome()).isEmpty();
        assertThat(notice.inboxes()).isEmpty();
        assertThat(notice.toString()).doesNotContain("token-1")
                .isEqualTo("HumanNotice[work=REQ-7, request=request-1, kind=review, agent=design.components, "
                        + "step=design.components#1, rule=always, event=opened, inboxes=[]]");
    }

    @Test
    void aNoticeWithAnOutcomeIsDecidedAndCarriesNoLink() {
        HumanNotice notice = new HumanNotice(WORK, "request-1", "review", "design.components", "design.components#1",
                "always", "Review the design.components output", 1_000, LINK_WORK, null, "approve",
                List.of("team"));

        assertThat(notice.event()).isEqualTo("decided");
        assertThat(notice.link()).isEmpty();
        assertThat(notice.inboxes()).containsExactly("team");
    }
}
