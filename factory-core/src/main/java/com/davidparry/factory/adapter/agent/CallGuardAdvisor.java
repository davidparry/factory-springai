package com.davidparry.factory.adapter.agent;

import java.util.Objects;

import org.springframework.ai.chat.client.ChatClientAttributes;
import org.springframework.ai.chat.client.ChatClientRequest;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.advisor.api.CallAdvisor;
import org.springframework.ai.chat.client.advisor.api.CallAdvisorChain;
import org.springframework.core.Ordered;

import com.davidparry.factory.adapter.improvement.Replay;
import com.davidparry.factory.adapter.improvement.ReplayTexts;
import com.davidparry.factory.adapter.llm.ProviderSupport;

/**
 * Guards every request the model receives, not just the first: it sits inside the tool-call loop
 * and inside schema repairs, so tool results and repair notes that pile up are budgeted too.
 *
 * <p>Before the call it refuses a request larger than the agent's prompt ceiling, larger than the
 * run has tokens left for, or over a dollar limit. After the call it records usage, refuses a reply
 * whose reported prompt is far smaller than the estimate when the provider drops the start of an
 * overflowing prompt without an error, as Ollama does, and fails a reply that did not stop
 * normally, such as one cut at the output limit or refused. Each client talks to one provider, so
 * its guard reads replies the way that provider writes them.
 */
public final class CallGuardAdvisor implements CallAdvisor {

    /** Inside the tool loop and the schema repairs, outside the model call itself. */
    public static final int ORDER = Ordered.LOWEST_PRECEDENCE - 1000;

    private final ProviderSupport provider;

    public CallGuardAdvisor(ProviderSupport provider) {
        this.provider = Objects.requireNonNull(provider, "provider");
    }

    @Override
    public ChatClientResponse adviseCall(ChatClientRequest request, CallAdvisorChain chain) {
        if (!(request.context().get(CallTrace.KEY) instanceof CallTrace trace)) {
            ChatClientResponse response = chain.nextCall(request);
            Replay.model("untraced", ReplayTexts.prompt(request.prompt()), ReplayTexts.response(response.chatResponse()));
            return response;
        }
        boolean nativeOutput = Boolean.TRUE
                .equals(request.context().get(ChatClientAttributes.STRUCTURED_OUTPUT_NATIVE.getKey()));
        Object format = nativeOutput ? null : request.context().get(ChatClientAttributes.OUTPUT_FORMAT.getKey());
        int raw = PromptTokens.estimate(trace.estimator()::raw, request.prompt(),
                format instanceof String text ? text : null);
        String prompt = ReplayTexts.prompt(request.prompt());
        try {
            trace.beforeCall(trace.estimator().scale(raw));
            ChatClientResponse response = chain.nextCall(request);
            trace.afterCall(raw, response.chatResponse(), this.provider);
            Replay.model(trace.model(), prompt, ReplayTexts.response(response.chatResponse()));
            return response;
        }
        catch (RuntimeException ex) {
            Replay.model(trace.model(), prompt, "failed: " + ex.getClass().getSimpleName());
            throw ex;
        }
    }

    @Override
    public String getName() {
        return "factory-call-guard";
    }

    @Override
    public int getOrder() {
        return ORDER;
    }
}
