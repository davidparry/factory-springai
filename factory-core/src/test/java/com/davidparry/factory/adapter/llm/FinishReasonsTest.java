package com.davidparry.factory.adapter.llm;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.ai.chat.metadata.ChatGenerationMetadata;
import org.springframework.ai.chat.metadata.FinishReasonCategory;

import com.davidparry.factory.domain.agent.StepFailure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class FinishReasonsTest {

    @ParameterizedTest
    @CsvSource({ "end_turn", "stop_sequence", "tool_use", "STOP", "TOOL_CALLS", "stop" })
    void eachProvidersNormalStopOrToolCallIsNoFailure(String reason) {
        assertThat(FinishReasons.check(ended(reason))).isEmpty();
    }

    @Test
    void theCategoryTheProviderSetIsReadRatherThanItsRawReason() {
        assertThat(FinishReasons.check(ended("FUNCTION_CALL", FinishReasonCategory.TOOL_CALL)))
                .as("OpenAI files its legacy function_call under TOOL_CALL").isEmpty();
    }

    @Test
    void aMissingReasonIsANormalStop() {
        assertThat(FinishReasons.check(null)).isEmpty();
        assertThat(FinishReasons.check(ChatGenerationMetadata.NULL)).isEmpty();
        assertThat(FinishReasons.check(ended(" "))).isEmpty();
        assertThat(FinishReasons.check(mock(ChatGenerationMetadata.class)))
                .as("metadata that names no category").isEmpty();
    }

    @ParameterizedTest
    @CsvSource({ "max_tokens", "LENGTH", "length" })
    void stoppingAtTheOutputLimitIsATruncatedReplyWorthOneRetry(String reason) {
        assertThat(FinishReasons.check(ended(reason))).get()
                .isInstanceOf(StepFailure.Semantic.class)
                .extracting(StepFailure::reason).isEqualTo("output-truncated");
    }

    @Test
    void aRefusalIsFinal() {
        assertThat(FinishReasons.check(ended("refusal"))).get().isInstanceOf(StepFailure.Fatal.class)
                .extracting(StepFailure::reason).isEqualTo("refused");
        assertThat(FinishReasons.check(ended("CONTENT_FILTER"))).get().isInstanceOf(StepFailure.Fatal.class)
                .extracting(StepFailure::detail).isEqualTo("the provider declined to answer (content_filter)");
    }

    @Test
    void aRefusalReportedBesideANormalStopDoesNotNameTheStop() {
        assertThat(FinishReasons.check(ended("STOP", FinishReasonCategory.FILTERED))).get()
                .extracting(StepFailure::reason, StepFailure::detail)
                .containsExactly("refused", "the provider declined to answer");
    }

    @ParameterizedTest
    @CsvSource({ "model_context_window_exceeded", "context_window_exceeded" })
    void theProvidersOwnWindowLimitIsAContextBudgetFailureNotATruncatedReply(String reason) {
        assertThat(FinishReasons.check(ended(reason, FinishReasonCategory.TRUNCATED))).get()
                .isInstanceOf(StepFailure.Fatal.class)
                .extracting(StepFailure::reason).isEqualTo("context-budget");
    }

    @Test
    void theToolLoopsLimitReplyIsASemanticFailure() {
        assertThat(FinishReasons.check(ended("toolCallLimitExceeded"))).get()
                .isInstanceOf(StepFailure.Semantic.class)
                .extracting(StepFailure::reason).isEqualTo("tool-limit");
    }

    @Test
    void theToolLoopsOwnCheckLeavesEveryOtherReasonToTheCheckOnEachCall() {
        assertThat(FinishReasons.toolLoop("toolCallLimitExceeded")).get()
                .extracting(StepFailure::reason).isEqualTo("tool-limit");
        assertThat(FinishReasons.toolLoop("max_tokens")).isEmpty();
        assertThat(FinishReasons.toolLoop(null)).isEmpty();
    }

    @Test
    void anUnknownReasonIsNamedButSanitised() {
        assertThat(FinishReasons.check(ended("pause_turn"))).get()
                .extracting(StepFailure::reason, StepFailure::detail)
                .containsExactly("unexpected-finish", "the reply ended with finish reason pause_turn");
        assertThat(FinishReasons.check(ended("weird <b> code")).orElseThrow().detail()).doesNotContain("<")
                .endsWith("weirdbcode");
        assertThat(FinishReasons.check(ended("x".repeat(60))).orElseThrow().detail())
                .endsWith(" " + "x".repeat(40));
    }

    private static ChatGenerationMetadata ended(String reason) {
        return ChatGenerationMetadata.builder().finishReason(reason).build();
    }

    private static ChatGenerationMetadata ended(String reason, FinishReasonCategory category) {
        return ChatGenerationMetadata.builder().finishReason(reason).finishReasonCategory(category).build();
    }
}
