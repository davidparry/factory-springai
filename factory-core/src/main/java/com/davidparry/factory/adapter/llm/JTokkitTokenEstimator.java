package com.davidparry.factory.adapter.llm;

import com.knuddels.jtokkit.api.EncodingType;
import org.springframework.ai.tokenizer.JTokkitTokenCountEstimator;

import com.davidparry.factory.domain.model.TokenEstimator;

/**
 * Spring AI's JTokkit estimator on {@code o200k_base}: exact for OpenAI's current models, and a
 * close stand-in for Qwen and Claude once the profile's token-multiplier is applied.
 */
public final class JTokkitTokenEstimator implements TokenEstimator {

    private final JTokkitTokenCountEstimator delegate = new JTokkitTokenCountEstimator(EncodingType.O200K_BASE);

    @Override
    public int estimate(String text) {
        return text == null || text.isEmpty() ? 0 : this.delegate.estimate(text);
    }
}
