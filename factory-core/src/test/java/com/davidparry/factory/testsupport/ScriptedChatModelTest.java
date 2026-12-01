package com.davidparry.factory.testsupport;

import java.time.Duration;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * The fixture every other test leans on, so it gets its own tests.
 */
class ScriptedChatModelTest {

    @Test
    void replaysScriptedTextInOrder() {
        ScriptedChatModel model = ScriptedChatModel.scripted().respondsWith("first").respondsWith("second");

        assertThat(model.call(new Prompt("a")).getResult().getOutput().getText()).isEqualTo("first");
        assertThat(model.call(new Prompt("b")).getResult().getOutput().getText()).isEqualTo("second");
        assertThat(model.isScriptExhausted()).isTrue();
    }

    @Test
    void recordsEveryPromptSoTestsCanAssertWhatWasSent() {
        ScriptedChatModel model = ScriptedChatModel.scripted().respondsWith("ok").respondsWith("ok");

        model.call(new Prompt("requirements for AC-1"));
        model.call(new Prompt("follow up"));

        assertThat(model.callCount()).isEqualTo(2);
        assertThat(model.lastPrompt().getContents()).contains("follow up");
        assertThat(model.recordedPrompts()).hasSize(2);
    }

    @Test
    void emitsToolCallsWithoutAFinishReasonOfAnyOneProvider() {
        ScriptedChatModel model = ScriptedChatModel.scripted().respondsWithToolCall("searchRequirements", "{\"q\":\"AC-1\"}");

        ChatResponse response = model.call(new Prompt("find it"));

        assertThat(response.hasToolCalls()).isTrue();
        assertThat(response.getResult().getOutput().getToolCalls())
                .singleElement()
                .satisfies(call -> {
                    assertThat(call.name()).isEqualTo("searchRequirements");
                    assertThat(call.arguments()).isEqualTo("{\"q\":\"AC-1\"}");
                });
        assertThat(response.getResult().getMetadata().getFinishReason()).isNull();
    }

    @Test
    void throwsTheScriptedProviderError() {
        ScriptedChatModel model = ScriptedChatModel.scripted().fails(new IllegalStateException("upstream 503"));

        assertThatThrownBy(() -> model.call(new Prompt("x")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("upstream 503");
    }

    @Test
    void delaysSoTimeoutGuardrailsCanBeTested() {
        ScriptedChatModel model = ScriptedChatModel.scripted().delaysFor(Duration.ofMillis(50), "slow");

        long start = System.nanoTime();
        ChatResponse response = model.call(new Prompt("x"));

        assertThat(Duration.ofNanos(System.nanoTime() - start)).isGreaterThanOrEqualTo(Duration.ofMillis(45));
        assertThat(response.getResult().getOutput().getText()).isEqualTo("slow");
    }

    @Test
    void failsLoudlyWhenTheCodeCallsTheModelMoreOftenThanScripted() {
        ScriptedChatModel model = ScriptedChatModel.scripted().respondsWith("only one");
        model.call(new Prompt("a"));

        assertThatIllegalStateException()
                .isThrownBy(() -> model.call(new Prompt("b")))
                .withMessageContaining("ran out of script");
    }

    @Test
    void streamsTheSameScriptedResponse() {
        ScriptedChatModel model = ScriptedChatModel.scripted().respondsWith("streamed");

        assertThat(model.stream(new Prompt("x")).blockFirst().getResult().getOutput().getText())
                .isEqualTo("streamed");
    }

    @Test
    void reportsScriptedUsageSoTokenBudgetsCanBeAccumulated() {
        ScriptedChatModel model = ScriptedChatModel.scripted()
                .respondsWithJson(java.util.Map.of("status", "READY"))
                .respondsWithUsage("{\"status\":\"READY\"}", 900, 50);

        ChatResponse unscripted = model.call(new Prompt("x"));
        ChatResponse scripted = model.call(new Prompt("x"));

        assertThat(unscripted.getResult().getOutput().getText()).isEqualTo("{\"status\":\"READY\"}");
        assertThat(unscripted.getMetadata().getUsage().getTotalTokens())
                .as("no usage unless scripted, so truncation checks never see a made-up prompt size")
                .isZero();
        assertThat(scripted.getMetadata().getUsage().getPromptTokens()).isEqualTo(900);
        assertThat(scripted.getMetadata().getUsage().getTotalTokens()).isEqualTo(950);
    }

    @Test
    void reportsScriptedCacheUsageBesideThePromptTokens() {
        ChatResponse cached = ScriptedChatModel.scripted().respondsWithUsage("{}", 100, 50, 800, 60)
                .call(new Prompt("x"));

        assertThat(cached.getMetadata().getUsage().getPromptTokens()).isEqualTo(100);
        assertThat(cached.getMetadata().getUsage().getCacheReadInputTokens()).isEqualTo(800);
        assertThat(cached.getMetadata().getUsage().getCacheWriteInputTokens()).isEqualTo(60);
    }

    @Test
    void refusesToReportALastPromptBeforeAnyCall() {
        assertThatIllegalStateException().isThrownBy(() -> ScriptedChatModel.scripted().lastPrompt());
    }
}
