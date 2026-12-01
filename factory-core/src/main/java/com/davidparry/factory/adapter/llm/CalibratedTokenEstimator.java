package com.davidparry.factory.adapter.llm;

import java.util.Objects;

import com.davidparry.factory.domain.model.TokenEstimator;

/**
 * The local estimate times a per-model multiplier that learns from what the provider reports.
 *
 * <p>Until {@link #WARM_UP_CALLS} prompts have been observed the profile's token-multiplier is
 * used as written. After that the multiplier follows a moving average of reported prompt tokens
 * over the local estimate, with a small margin on top, and never drops below 1. Prompts too short
 * to say anything about the ratio are not observed.
 */
public final class CalibratedTokenEstimator implements TokenEstimator {

    static final int MIN_SAMPLE_TOKENS = 64;

    static final int WARM_UP_CALLS = 3;

    static final double SMOOTHING = 0.2;

    static final double MARGIN = 1.05;

    private final TokenEstimator base;

    private final double configured;

    private double observedRatio;

    private int samples;

    public CalibratedTokenEstimator(TokenEstimator base, double configuredMultiplier) {
        this.base = Objects.requireNonNull(base, "base");
        if (!(configuredMultiplier > 0)) {
            throw new IllegalArgumentException("A token multiplier must be positive, not " + configuredMultiplier);
        }
        this.configured = configuredMultiplier;
    }

    @Override
    public int estimate(String text) {
        return scale(this.base.estimate(text));
    }

    /** The local tokenizer's count, before any multiplier. */
    public int raw(String text) {
        return this.base.estimate(text);
    }

    /** {@code rawTokens} times the current multiplier, rounded up. */
    public int scale(int rawTokens) {
        return (int) Math.ceil(rawTokens * multiplier());
    }

    /**
     * The profile's multiplier until {@link #WARM_UP_CALLS} prompts are observed, then the observed
     * ratio with its margin, never below 1.
     */
    public synchronized double multiplier() {
        if (this.samples < WARM_UP_CALLS) {
            return this.configured;
        }
        return Math.max(1.0, this.observedRatio * MARGIN);
    }

    /** Folds in one call's reported prompt size against the local count of the same prompt. */
    public synchronized void observe(int rawTokens, int reportedTokens) {
        if (rawTokens < MIN_SAMPLE_TOKENS || reportedTokens <= 0) {
            return;
        }
        double ratio = (double) reportedTokens / rawTokens;
        this.observedRatio = this.samples == 0 ? ratio : this.observedRatio + SMOOTHING * (ratio - this.observedRatio);
        this.samples++;
    }
}
