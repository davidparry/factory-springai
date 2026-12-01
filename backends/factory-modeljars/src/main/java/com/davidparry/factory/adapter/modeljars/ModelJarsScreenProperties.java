package com.davidparry.factory.adapter.modeljars;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** {@code factory.screen.*}: the model that screens text sent to the factory when the screen's backend is modeljars. */
@ConfigurationProperties("factory.screen")
public class ModelJarsScreenProperties {

    /** The screen sends up to 6,000 characters at a time, which this fits with its questions even at a token each. */
    static final int MIN_WINDOW = 8192;

    /**
     * The marker coordinate of the model that screens. It needs a profile that pins the marker's
     * weights and a place on {@code factory.models.allowed}.
     */
    private String model = "org.modeljars.huggingface:qwen.qwen3-8b-gguf.q4_k_m:3.0.0-q4_k_m.3";

    /** The window the model opens with, which sizes its KV cache. */
    private int numCtx = MIN_WINDOW;

    public String getModel() {
        return this.model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public int getNumCtx() {
        return this.numCtx;
    }

    public void setNumCtx(int numCtx) {
        this.numCtx = numCtx;
    }

    /** The model's window; refused below {@link #MIN_WINDOW}. */
    int window() {
        if (this.numCtx < MIN_WINDOW) {
            throw new IllegalStateException(
                    "factory.screen.num-ctx is %d; set %d or more, which fits the most text the screen sends at once with its questions"
                        .formatted(this.numCtx, MIN_WINDOW));
        }
        return this.numCtx;
    }
}
