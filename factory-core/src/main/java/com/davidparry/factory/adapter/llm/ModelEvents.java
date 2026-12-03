package com.davidparry.factory.adapter.llm;

import java.util.Objects;
import java.util.Set;
import java.util.function.Function;

import com.embabel.agent.api.event.AgentProcessEvent;
import com.embabel.agent.api.event.AgenticEventListener;
import com.embabel.agent.api.event.LlmCallFailedEvent;
import com.embabel.agent.api.event.LlmInvocationEvent;

import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.StepFailure;

/**
 * Learns from every model call Embabel makes: a call that failed because its model is down, rate
 * limited, refusing the key or missing puts the model on cooldown, so the action's retry moves to
 * the next model; a call that returned adds its tokens and cost to the spend budgets, under the
 * agent the call ran for.
 */
public final class ModelEvents implements AgenticEventListener {

    static final Set<String> COOLING = Set.of(ReasonCode.PROVIDER_UNAVAILABLE.code(), ReasonCode.RATE_LIMITED.code(),
            ReasonCode.UNAUTHORIZED.code(), ReasonCode.NOT_FOUND.code(), ReasonCode.TIMEOUT.code(),
            ReasonCode.SPEND_LIMIT.code());

    private final ModelCooldowns cooldowns;

    private final SpendLedger spend;

    private final Function<Throwable, StepFailure> classifier;

    private final Set<String> agents;

    /**
     * @param classifier reads a failed call's exception the way a step does
     * @param agents the agent ids, which a step's calls carry as their interaction id
     */
    public ModelEvents(ModelCooldowns cooldowns, SpendLedger spend, Function<Throwable, StepFailure> classifier,
            Set<String> agents) {
        this.cooldowns = Objects.requireNonNull(cooldowns, "cooldowns");
        this.spend = Objects.requireNonNull(spend, "spend");
        this.classifier = Objects.requireNonNull(classifier, "classifier");
        this.agents = Set.copyOf(agents);
    }

    @Override
    public void onProcessEvent(AgentProcessEvent event) {
        switch (event) {
            case LlmCallFailedEvent failed -> {
                StepFailure failure = this.classifier.apply(failed.getThrowable());
                if (COOLING.contains(failure.reason())) {
                    this.cooldowns.cool(failed.getRequest().getLlmMetadata().getName());
                }
            }
            case LlmInvocationEvent invoked -> {
                var invocation = invoked.getInvocation();
                Integer total = invocation.getUsage().getTotalTokens();
                long micros = Math.round(invocation.cost() * 1_000_000);
                String agent = this.agents.contains(invoked.getInteractionId()) ? invoked.getInteractionId() : null;
                this.spend.record(agent, invocation.getLlmMetadata().getName(), total == null ? 0 : total, micros);
            }
            default -> {
            }
        }
    }
}
