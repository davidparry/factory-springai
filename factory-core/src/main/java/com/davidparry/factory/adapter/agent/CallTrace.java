package com.davidparry.factory.adapter.agent;

import java.util.EnumSet;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import org.springframework.ai.chat.metadata.ChatResponseMetadata;
import org.springframework.ai.chat.metadata.RateLimit;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;

import com.davidparry.factory.adapter.llm.CalibratedTokenEstimator;
import com.davidparry.factory.adapter.llm.CostGuard;
import com.davidparry.factory.adapter.llm.FinishReasons;
import com.davidparry.factory.adapter.llm.ProviderSupport;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentObserver;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.RunBudget;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.agent.StepFailureException;
import com.davidparry.factory.domain.model.PromptUsage;

/**
 * One attempt's record of its model calls, which also refuses a call over the prompt ceiling, the
 * run's remaining tokens or a dollar limit, and fails a reply that read a cut prompt or did not
 * stop normally. It travels in the request context, so it sees every call the tool loop and schema
 * repairs make, and it keeps the usage of calls whose reply could not be parsed.
 */
final class CallTrace {

    static final String KEY = "factory.call-trace";

    /** The failures {@link #fail} also counts as a guardrail violation. */
    private static final Set<ReasonCode> GUARDRAILS = EnumSet.of(ReasonCode.OUTPUT_TRUNCATED,
            ReasonCode.CONTEXT_BUDGET, ReasonCode.TOOL_MINIMUM);

    private final AgentId agent;

    private final String model;

    private final CalibratedTokenEstimator estimator;

    private final int promptCeiling;

    private final RunBudget run;

    private final CostGuard costs;

    private final ContextSettings settings;

    private final AgentObserver observer;

    private int modelCalls;

    private int finalResponses;

    private PromptUsage prompt = PromptUsage.NONE;

    private long completionTokens;

    private long costMicros;

    private RateLimit rateLimit;

    CallTrace(AgentId agent, String model, CalibratedTokenEstimator estimator, int promptCeiling, RunBudget run,
            CostGuard costs, ContextSettings settings, AgentObserver observer) {
        this.agent = Objects.requireNonNull(agent, "agent");
        this.model = model;
        this.estimator = Objects.requireNonNull(estimator, "estimator");
        this.promptCeiling = promptCeiling;
        this.run = Objects.requireNonNull(run, "run");
        this.costs = Objects.requireNonNull(costs, "costs");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.observer = Objects.requireNonNull(observer, "observer");
    }

    CalibratedTokenEstimator estimator() {
        return this.estimator;
    }

    /** The model the calls go to; {@code unprofiled} when it has no profile. */
    String model() {
        return this.model;
    }

    /**
     * Refuses a request that does not fit the window or the run's remaining tokens, or that could take
     * the call or the spend on its model over a dollar limit.
     */
    void beforeCall(int estimate) {
        if (estimate > this.promptCeiling) {
            throw refused(ReasonCode.CONTEXT_BUDGET, "the request holds about %d tokens; calls on '%s' may use %d"
                    .formatted(estimate, this.model, this.promptCeiling));
        }
        if (this.run.limited() && !this.run.allows(spent() + estimate)) {
            throw refused(ReasonCode.TOKEN_BUDGET, "the run has %d of %d tokens left and this call needs about %d"
                    .formatted(Math.max(0, this.run.remaining() - spent()), this.run.maxTokens(), estimate));
        }
        Optional<String> overspend = this.costs.refusal(this.costMicros, estimate);
        if (overspend.isPresent()) {
            throw refused(ReasonCode.COST_BUDGET, overspend.get());
        }
    }

    /**
     * Records usage as {@code provider} bills it, then refuses a reply that read a cut prompt or ended
     * abnormally. A response always has metadata, though a provider may leave its usage or rate limits out.
     */
    void afterCall(int rawEstimate, ChatResponse response, ProviderSupport provider) {
        this.modelCalls++;
        if (response == null) {
            return;
        }
        int reportedPrompt = 0;
        ChatResponseMetadata metadata = response.getMetadata();
        if (metadata.getRateLimit() != null) {
            this.rateLimit = metadata.getRateLimit();
        }
        Usage usage = metadata.getUsage();
        if (usage != null) {
            PromptUsage read = provider.promptUsage(usage);
            long completion = usage.getCompletionTokens() == null ? 0 : usage.getCompletionTokens();
            reportedPrompt = (int) Math.min(Integer.MAX_VALUE, read.total());
            this.prompt = this.prompt.plus(read);
            this.completionTokens += completion;
            this.costMicros += this.costs.costMicros(read, completion);
        }
        if (provider.cutsLongPrompts() && rawEstimate >= this.settings.truncationMinTokens()
                && reportedPrompt > 0 && reportedPrompt < this.settings.truncationRatio() * rawEstimate) {
            throw refused(ReasonCode.CONTEXT_TRUNCATED,
                    "'%s' read %d of about %d prompt tokens, so the start of the prompt was dropped".formatted(
                            this.model, reportedPrompt, rawEstimate));
        }
        this.estimator.observe(rawEstimate, reportedPrompt);
        if (!response.hasToolCalls()) {
            this.finalResponses++;
        }
        Generation result = response.getResult();
        FinishReasons.check(result == null ? null : result.getMetadata()).ifPresent(failure -> {
            throw fail(failure);
        });
    }

    /** What fails the attempt for {@code failure}, once the guardrails behind it are counted. */
    StepFailureException fail(StepFailure failure) {
        GUARDRAILS.stream().filter(failure::is).findFirst()
                .ifPresent(rule -> this.observer.guardrailViolated(this.agent, this.model, rule));
        return new StepFailureException(failure);
    }

    private StepFailureException refused(ReasonCode rule, String detail) {
        this.observer.guardrailViolated(this.agent, this.model, rule);
        return new StepFailureException(new StepFailure.Fatal(rule, detail));
    }

    int modelCalls() {
        return this.modelCalls;
    }

    /** Schema repairs: every final reply after the first was the model being asked again. */
    int repairs() {
        return Math.max(0, this.finalResponses - 1);
    }

    /** Every prompt token the calls read, from the cache or not. */
    long promptTokens() {
        return this.prompt.total();
    }

    /** The same prompt tokens by how the provider bills them. */
    PromptUsage prompt() {
        return this.prompt;
    }

    long completionTokens() {
        return this.completionTokens;
    }

    long spent() {
        return promptTokens() + this.completionTokens;
    }

    /** What the calls cost at the model's prices, in micro-dollars: 0 when it has none. */
    long costMicros() {
        return this.costMicros;
    }

    /** The provider's rate limits as of the latest reply, or {@code null} before any. */
    RateLimit rateLimit() {
        return this.rateLimit;
    }
}
