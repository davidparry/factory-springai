package com.davidparry.factory.adapter.agent;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

import org.springframework.ai.chat.client.ChatClientRequest;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.advisor.api.CallAdvisor;
import org.springframework.ai.chat.client.advisor.api.CallAdvisorChain;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.core.Ordered;

import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.agent.ToolContract;

/**
 * After the tool loop, refuses a final reply whose pack tools ran fewer times than the contract
 * requires. A reply that still asks for tools is left alone: the loop has not finished.
 */
public final class ToolContractAdvisor implements CallAdvisor {

    /** Before {@code ToolCallingAdvisor}, so this after-step runs once the tool rounds return. */
    public static final int ORDER = Ordered.HIGHEST_PRECEDENCE + 200;

    private final ToolContract contract;

    public ToolContractAdvisor(ToolContract contract) {
        this.contract = Objects.requireNonNull(contract, "contract");
    }

    @Override
    public ChatClientResponse adviseCall(ChatClientRequest request, CallAdvisorChain chain) {
        ChatClientResponse response = chain.nextCall(request);
        if (this.contract.minimums().isEmpty() || stillCallingTools(response)) {
            return response;
        }
        if (!(request.context().get(ToolCallLedger.KEY) instanceof ToolCallLedger ledger)) {
            throw new IllegalStateException("a tool contract needs the call's tool ledger");
        }
        List<ToolContract.Shortfall> shortfalls = this.contract.unmet(ledger.counts());
        if (shortfalls.isEmpty()) {
            return response;
        }
        String detail = shortfalls.stream().map(ToolContract.Shortfall::detail).collect(Collectors.joining(", "));
        if (!(request.context().get(CallTrace.KEY) instanceof CallTrace trace)) {
            throw new IllegalStateException("a tool contract needs the call trace");
        }
        throw trace.fail(new StepFailure.Semantic(ReasonCode.TOOL_MINIMUM, detail));
    }

    private static boolean stillCallingTools(ChatClientResponse response) {
        ChatResponse chat = response == null ? null : response.chatResponse();
        return chat != null && chat.hasToolCalls();
    }

    @Override
    public String getName() {
        return "factory-tool-contract";
    }

    @Override
    public int getOrder() {
        return ORDER;
    }
}
