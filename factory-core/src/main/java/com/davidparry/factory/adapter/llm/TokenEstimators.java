package com.davidparry.factory.adapter.llm;

import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

import com.davidparry.factory.domain.model.TokenEstimator;

/**
 * One calibrated estimator per model, shared by every agent on that model so that each call's
 * reported usage improves the estimates of all of them.
 */
public final class TokenEstimators {

    private final TokenEstimator base;

    private final Map<String, CalibratedTokenEstimator> byModel = new ConcurrentHashMap<>();

    public TokenEstimators(TokenEstimator base) {
        this.base = Objects.requireNonNull(base, "base");
    }

    public CalibratedTokenEstimator forModel(ResolvedModel model) {
        return this.byModel.computeIfAbsent(model.model(),
                id -> new CalibratedTokenEstimator(this.base, model.profile().tokenMultiplier()));
    }
}
