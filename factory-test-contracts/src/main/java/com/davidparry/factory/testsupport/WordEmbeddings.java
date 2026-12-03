package com.davidparry.factory.testsupport;

import java.util.List;
import java.util.Locale;

import com.embabel.common.ai.model.EmbeddingService;
import com.embabel.common.ai.model.PricingModel;

/**
 * An embedding model for tests that counts a few words: texts that share them are near, texts that
 * share none are far. Every text gets a small constant component, so no vector is zero.
 */
public final class WordEmbeddings implements EmbeddingService {

    /** The words each dimension counts, after the constant one. */
    public static final List<String> WORDS = List.of("invoice", "refund", "currency", "password", "login",
            "shipping", "tax", "report");

    @Override
    public float[] embed(String text) {
        String lower = text.toLowerCase(Locale.ROOT);
        float[] vector = new float[WORDS.size() + 1];
        vector[0] = 0.1f;
        for (int i = 0; i < WORDS.size(); i++) {
            vector[i + 1] = lower.split(WORDS.get(i), -1).length - 1;
        }
        return vector;
    }

    @Override
    public List<float[]> embed(List<String> texts) {
        return texts.stream().map(this::embed).toList();
    }

    @Override
    public int getDimensions() {
        return WORDS.size() + 1;
    }

    @Override
    public String getName() {
        return "word-counts";
    }

    @Override
    public String getProvider() {
        return "test";
    }

    @Override
    public PricingModel getPricingModel() {
        return PricingModel.getALL_YOU_CAN_EAT();
    }
}
