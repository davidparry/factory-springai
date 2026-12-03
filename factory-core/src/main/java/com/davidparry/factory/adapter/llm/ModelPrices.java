package com.davidparry.factory.adapter.llm;

import java.math.BigDecimal;
import java.util.Objects;

import com.embabel.common.ai.model.PricingModel;

/**
 * What a model costs, in US dollars per million input and output tokens. Embabel prices each call
 * with it, and the spend budgets count those prices.
 */
public record ModelPrices(BigDecimal input, BigDecimal output) {

    public ModelPrices {
        Objects.requireNonNull(input, "input");
        Objects.requireNonNull(output, "output");
        if (input.signum() < 0 || output.signum() < 0) {
            throw new IllegalArgumentException("A model's prices cannot be negative");
        }
    }

    /** These prices as Embabel's per-token pricing model. */
    public PricingModel pricing() {
        return PricingModel.usdPer1MTokens(this.input.doubleValue(), this.output.doubleValue());
    }
}
