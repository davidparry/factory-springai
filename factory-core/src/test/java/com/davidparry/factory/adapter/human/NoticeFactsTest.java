package com.davidparry.factory.adapter.human;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.HumanLinks;
import com.davidparry.factory.domain.run.HumanNotice;

import static org.assertj.core.api.Assertions.assertThat;

class NoticeFactsTest {

    @Test
    void aRequestForAReviewOrForADecisionSaysWhichIsNeeded() {
        assertThat(NoticeFacts.of(opened("review")).facts().getFirst())
                .isEqualTo(new NoticeFacts.Fact("Needed", "A review"));
        assertThat(NoticeFacts.of(opened("decision")).facts().getFirst())
                .isEqualTo(new NoticeFacts.Fact("Needed", "A decision"));
    }

    private static HumanNotice opened(String kind) {
        return new HumanNotice(new WorkId("REQ-1"), "request-1", kind, "readiness", "readiness#2", "tries",
                "Readiness needs a person", Instant.parse("2026-12-07T09:00:00Z").toEpochMilli(),
                HumanLinks.work("hash-1"), "https://hitl.example.test/r#token-1", "", List.of("design-review"));
    }
}
