package com.davidparry.factory.adapter.agent;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClientRequest;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.advisor.api.CallAdvisorChain;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;

import com.davidparry.factory.adapter.llm.CalibratedTokenEstimator;
import com.davidparry.factory.adapter.llm.CostGuard;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.RunBudget;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.agent.StepFailureException;
import com.davidparry.factory.domain.agent.ToolContract;
import com.davidparry.factory.domain.agent.ToolId;
import com.davidparry.factory.testsupport.RecordingAgentObserver;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ToolContractAdvisorTest {

    private static final String SECRET = "secret requirement text";

    private final ToolId board = new ToolId("board");

    private final ToolContract contract = new ToolContract(Map.of(this.board, 1));

    @Test
    void aMetLedgerReturnsTheResponse() {
        ToolCallLedger ledger = new ToolCallLedger();
        ledger.record(this.board);
        ChatClientResponse response = reply("done");

        ChatClientResponse returned = new ToolContractAdvisor(this.contract).adviseCall(request(ledger, trace(null)),
                chain(response));

        assertThat(returned).isSameAs(response);
    }

    @Test
    void aShortLedgerFailsWithCountsAndNotTheUserText() {
        RecordingAgentObserver observer = new RecordingAgentObserver();
        ToolCallLedger ledger = new ToolCallLedger();

        assertThatThrownBy(() -> new ToolContractAdvisor(this.contract).adviseCall(request(ledger, trace(observer)),
                chain(reply("done")))).isInstanceOf(StepFailureException.class).satisfies(thrown -> {
                    StepFailure failure = ((StepFailureException) thrown).failure();
                    assertThat(failure).isInstanceOf(StepFailure.Semantic.class);
                    assertThat(failure.is(ReasonCode.TOOL_MINIMUM)).isTrue();
                    assertThat(failure.detail()).isEqualTo("board 0/1");
                    assertThat(thrown.getMessage()).doesNotContain(SECRET);
                });
        assertThat(observer.violations()).containsExactly("design.components/tool-minimum");
    }

    @Test
    void aReplyThatStillHasToolCallsIsNotJudged() {
        ToolCallLedger ledger = new ToolCallLedger();
        AssistantMessage calling = AssistantMessage.builder()
                .content("")
                .toolCalls(List.of(new AssistantMessage.ToolCall("1", "function", "boardLast", "{}")))
                .build();
        ChatClientResponse response = new ChatClientResponse(new ChatResponse(List.of(new Generation(calling))),
                Map.of());

        ChatClientResponse returned = new ToolContractAdvisor(this.contract).adviseCall(request(ledger, trace(null)),
                chain(response));

        assertThat(returned).isSameAs(response);
    }

    @Test
    void anEmptyContractDoesNotRequireALedger() {
        ChatClientRequest request = new ChatClientRequest(new Prompt(SECRET), Map.of());
        ChatClientResponse response = reply("done");

        ChatClientResponse returned = new ToolContractAdvisor(ToolContract.none()).adviseCall(request, chain(response));

        assertThat(returned).isSameAs(response);
    }

    @Test
    void aContractOfMaximumsAloneDoesNotJudgeTheReply() {
        ChatClientRequest request = new ChatClientRequest(new Prompt(SECRET), Map.of());
        ChatClientResponse response = reply("done");
        ToolContract capped = new ToolContract(Map.of(), Map.of(this.board, 2));

        assertThat(new ToolContractAdvisor(capped).adviseCall(request, chain(response))).isSameAs(response);
    }

    @Test
    void aMissingLedgerIsAWiringBug() {
        ChatClientRequest request = new ChatClientRequest(new Prompt(SECRET), Map.of(CallTrace.KEY, trace(null)));

        assertThatThrownBy(() -> new ToolContractAdvisor(this.contract).adviseCall(request, chain(reply("done"))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("tool ledger");
    }

    @Test
    void aReplyWithoutAChatResponseIsJudgedOnTheLedger() {
        ToolCallLedger ledger = new ToolCallLedger();
        ledger.record(this.board);
        ChatClientResponse empty = new ChatClientResponse(null, Map.of());
        ToolContractAdvisor advisor = new ToolContractAdvisor(this.contract);

        assertThat(advisor.adviseCall(request(ledger, trace(null)), chain(empty))).isSameAs(empty);
        assertThat(advisor.adviseCall(request(ledger, trace(null)), chain(null))).isNull();
        assertThatThrownBy(() -> advisor.adviseCall(request(new ToolCallLedger(), trace(null)), chain(null)))
                .isInstanceOf(StepFailureException.class);
    }

    @Test
    void aShortLedgerWithoutTheCallTraceIsAWiringBug() {
        ChatClientRequest request = new ChatClientRequest(new Prompt(SECRET),
                Map.of(ToolCallLedger.KEY, new ToolCallLedger()));

        assertThatThrownBy(() -> new ToolContractAdvisor(this.contract).adviseCall(request, chain(reply("done"))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("call trace");
    }

    private ChatClientRequest request(ToolCallLedger ledger, CallTrace trace) {
        return new ChatClientRequest(new Prompt(SECRET), Map.of(ToolCallLedger.KEY, ledger, CallTrace.KEY, trace));
    }

    private static CallAdvisorChain chain(ChatClientResponse response) {
        return new CallAdvisorChain() {
            @Override
            public ChatClientResponse nextCall(ChatClientRequest request) {
                return response;
            }

            @Override
            public List<org.springframework.ai.chat.client.advisor.api.CallAdvisor> getCallAdvisors() {
                return List.of();
            }

            @Override
            public CallAdvisorChain copy(org.springframework.ai.chat.client.advisor.api.CallAdvisor advisor) {
                return this;
            }
        };
    }

    private static ChatClientResponse reply(String text) {
        return new ChatClientResponse(new ChatResponse(List.of(new Generation(new AssistantMessage(text)))), Map.of());
    }

    private static CallTrace trace(RecordingAgentObserver observer) {
        return new CallTrace(AgentId.DESIGN_COMPONENTS, "test-model", new CalibratedTokenEstimator(text -> 1, 1), 1000,
                RunBudget.unlimited(), CostGuard.none(), ContextSettings.defaults(),
                observer == null ? com.davidparry.factory.domain.agent.AgentObserver.none() : observer);
    }
}
