package com.davidparry.factory.adapter.llm;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.testsupport.OfflineProviders;

import static org.assertj.core.api.Assertions.assertThat;

class FinishReasonsTest {

    @ParameterizedTest
    @CsvSource({ "ANTHROPIC, end_turn", "ANTHROPIC, stop_sequence", "ANTHROPIC, tool_use", "OPENAI, STOP",
            "OPENAI, TOOL_CALLS", "OPENAI, function_call", "OLLAMA, stop" })
    void eachProvidersNormalStopIsNoFailure(ModelProvider provider, String reason) {
        assertThat(reasons(provider).check(reason)).isEmpty();
    }

    @ParameterizedTest
    @CsvSource({ "ANTHROPIC", "OPENAI", "OLLAMA" })
    void aMissingReasonIsANormalStop(ModelProvider provider) {
        assertThat(reasons(provider).check(null)).isEmpty();
        assertThat(reasons(provider).check(" ")).isEmpty();
    }

    @ParameterizedTest
    @CsvSource({ "ANTHROPIC, max_tokens", "OPENAI, LENGTH", "OLLAMA, length" })
    void stoppingAtTheOutputLimitIsATruncatedReplyWorthOneRetry(ModelProvider provider, String reason) {
        assertThat(reasons(provider).check(reason)).get()
                .isInstanceOf(StepFailure.Semantic.class)
                .extracting(StepFailure::reason).isEqualTo("output-truncated");
    }

    @Test
    void aRefusalIsFinal() {
        assertThat(reasons(ModelProvider.ANTHROPIC).check("refusal")).get().isInstanceOf(StepFailure.Fatal.class)
                .extracting(StepFailure::reason).isEqualTo("refused");
        assertThat(reasons(ModelProvider.OPENAI).check("CONTENT_FILTER")).get().isInstanceOf(StepFailure.Fatal.class)
                .extracting(StepFailure::detail).isEqualTo("the provider declined to answer (content_filter)");
    }

    @Test
    void theProvidersOwnWindowLimitIsAContextBudgetFailure() {
        assertThat(reasons(ModelProvider.ANTHROPIC).check("model_context_window_exceeded")).get()
                .isInstanceOf(StepFailure.Fatal.class)
                .extracting(StepFailure::reason).isEqualTo("context-budget");
    }

    @Test
    void anotherProvidersReasonIsUnexpected() {
        assertThat(reasons(ModelProvider.ANTHROPIC).check("length")).get()
                .extracting(StepFailure::reason).isEqualTo("unexpected-finish");
        assertThat(reasons(ModelProvider.OLLAMA).check("end_turn")).get()
                .extracting(StepFailure::reason).isEqualTo("unexpected-finish");
    }

    @ParameterizedTest
    @CsvSource({ "ANTHROPIC", "OPENAI", "OLLAMA" })
    void theToolLoopsLimitReplyIsASemanticFailureOnEveryProvider(ModelProvider provider) {
        assertThat(reasons(provider).check("toolCallLimitExceeded")).get()
                .isInstanceOf(StepFailure.Semantic.class)
                .extracting(StepFailure::reason).isEqualTo("tool-limit");
    }

    @Test
    void theToolLoopsOwnCheckLeavesEveryOtherReasonToTheProvider() {
        assertThat(FinishReasons.toolLoop("toolCallLimitExceeded")).get()
                .extracting(StepFailure::reason).isEqualTo("tool-limit");
        assertThat(FinishReasons.toolLoop("max_tokens")).isEmpty();
        assertThat(FinishReasons.toolLoop(null)).isEmpty();
    }

    @Test
    void anUnknownReasonIsNamedButSanitised() {
        assertThat(reasons(ModelProvider.ANTHROPIC).check("pause_turn")).get()
                .extracting(StepFailure::reason, StepFailure::detail)
                .containsExactly("unexpected-finish", "the reply ended with finish reason pause_turn");
        assertThat(reasons(ModelProvider.OPENAI).check("weird <b> code").orElseThrow().detail()).doesNotContain("<")
                .endsWith("weirdbcode");
    }

    private static FinishReasons reasons(ModelProvider provider) {
        return OfflineProviders.of(provider).finishReasons();
    }
}
