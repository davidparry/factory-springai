package com.davidparry.factory.adapter.llm;

import com.embabel.common.ai.model.TokenCountEstimator;
import com.knuddels.jtokkit.api.EncodingType;
import org.springframework.ai.tokenizer.JTokkitTokenCountEstimator;

/**
 * Spring AI's JTokkit estimator on {@code o200k_base}: exact for OpenAI's current models, and a
 * close stand-in for Qwen and Claude, for the prompt guard's estimate of what a call sends.
 */
public final class JTokkitTokenEstimator implements TokenCountEstimator<String> {

    private final JTokkitTokenCountEstimator delegate = new JTokkitTokenCountEstimator(EncodingType.O200K_BASE);

    @Override
    public int estimate(String text) {
        return text == null || text.isEmpty() ? 0 : this.delegate.estimate(text);
    }
}
