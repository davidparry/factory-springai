package com.davidparry.factory.domain.agent;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AttemptReportTest {

    @Test
    void aModelThatAnsweredWithoutRoutingLeavesNoRoute() {
        AttemptReport report = new AttemptReport();

        report.routing("qwen3:8b-q4_K_M", null);

        assertThat(report.model()).isEqualTo("qwen3:8b-q4_K_M");
        assertThat(report.routing()).isEmpty();
    }

    @Test
    void theRouteIsCopied() {
        AttemptReport report = new AttemptReport();
        List<String> routing = new ArrayList<>(List.of("claude-sonnet-5-5:rate-limited"));

        report.routing("qwen3:8b-q4_K_M", routing);
        routing.clear();

        assertThat(report.routing()).containsExactly("claude-sonnet-5-5:rate-limited");
    }

    @Test
    void theTokensArePromptAndCompletionTogether() {
        AttemptReport report = new AttemptReport();

        report.usage(1_200, 300, 2, 0, 0);

        assertThat(report.tokens()).isEqualTo(1_500);
    }
}
