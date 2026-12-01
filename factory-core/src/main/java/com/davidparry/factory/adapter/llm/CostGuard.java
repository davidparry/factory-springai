package com.davidparry.factory.adapter.llm;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Supplier;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.model.PromptUsage;

/**
 * The dollar limits one call of an agent on a model must stay inside, checked before every request
 * the call sends, each round of its tool loop and each schema repair included: the agent's per-call
 * limit against what the call has spent, and the rolling windows of the model and of the agent on it
 * against what the ledger holds plus what the call has spent. A request counts at the most it can
 * cost, its whole reserved reply included, which the provider enforces, so no request is sent that
 * could take a limit over unless its prompt is larger than estimated.
 */
public final class CostGuard {

    private static final CostGuard NONE = new CostGuard(null, null, null, null);

    private final AgentId agent;

    private final ResolvedModel model;

    private final Long perCallMicros;

    private final Supplier<List<ModelRouter.Limit>> windows;

    /**
     * {@code perCallMicros} is {@code null} for no per-call limit, and {@code windows}, which reads the
     * ledger each time it is asked, {@code null} for no window limits.
     */
    CostGuard(AgentId agent, ResolvedModel model, Long perCallMicros, Supplier<List<ModelRouter.Limit>> windows) {
        this.agent = agent;
        this.model = model;
        this.perCallMicros = perCallMicros;
        this.windows = windows;
    }

    /** No limits and no prices, for a call on a model without a profile. */
    public static CostGuard none() {
        return NONE;
    }

    /**
     * Why a request of about {@code promptTokens} must not be sent once the call has spent
     * {@code spentMicros}; empty when every limit still holds the most the request can cost.
     */
    public Optional<String> refusal(long spentMicros, long promptTokens) {
        if (this.model == null || (this.perCallMicros == null && this.windows == null)) {
            return Optional.empty();
        }
        long worst = this.model.worstCostMicros(promptTokens, this.model.maxTokens());
        if (this.perCallMicros != null && spentMicros + worst > this.perCallMicros) {
            return Optional.of("%s may spend %s per call on '%s'; this call has spent %s and its next request may cost %s"
                    .formatted(this.agent, usd(this.perCallMicros), this.model.model(), usd(spentMicros), usd(worst)));
        }
        if (this.windows != null) {
            for (ModelRouter.Limit limit : this.windows.get()) {
                long spent = limit.spent() + spentMicros;
                if (spent + worst > limit.most()) {
                    return Optional.of("%s may spend %s per %s; %s is spent and the next request may cost %s".formatted(
                            limit.holder(), usd(limit.most()), limit.window().name().toLowerCase(Locale.ROOT),
                            usd(spent), usd(worst)));
                }
            }
        }
        return Optional.empty();
    }

    /** What one request that read {@code prompt} and wrote {@code completionTokens} cost in micro-dollars; 0 when unpriced. */
    public long costMicros(PromptUsage prompt, long completionTokens) {
        return this.model == null ? 0 : this.model.profile().costMicros(prompt, completionTokens);
    }

    /** {@code micros} as US dollars, such as {@code $0.50} or {@code $0.00553}. */
    static String usd(long micros) {
        BigDecimal usd = BigDecimal.valueOf(micros, 6).stripTrailingZeros();
        return "$" + (usd.scale() < 2 ? usd.setScale(2) : usd).toPlainString();
    }
}
