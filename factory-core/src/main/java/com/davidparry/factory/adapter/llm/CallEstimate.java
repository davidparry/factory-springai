package com.davidparry.factory.adapter.llm;

import java.util.Objects;

/**
 * What the next call on one of an agent's models is expected to take, before its prompt is
 * planned: the fixed prompt and the task, the reply reserved for it, the tokens a call on the
 * model may occupy, and whether the request fits them. {@link ModelRouter#order} orders an agent's
 * models by these estimates.
 */
public record CallEstimate(ResolvedModel model, long promptTokens, long outputTokens, int usable, boolean fits) {

    public CallEstimate {
        Objects.requireNonNull(model, "model");
    }

    /** Micro-dollars at the model's prices, if the call cost the most it can; 0 when unpriced. */
    public long costMicros() {
        return this.model.worstCostMicros(this.promptTokens, this.outputTokens);
    }
}
