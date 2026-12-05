package com.davidparry.factory.adapter.modeljars;

import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.model.tool.DefaultToolCallingChatOptions;
import org.springframework.ai.tool.ToolCallback;

/**
 * Spring AI's tool-calling options with the three modeljars reads from each request: {@code numCtx},
 * the window the model is opened with; {@code seed}, where its sampler starts; and {@code think},
 * which picks the chat template with or without the thinking block. Tools ride along, so a model
 * ModelJars has not qualified for tool calling refuses them instead of answering without them.
 */
public final class ModelJarsChatOptions extends DefaultToolCallingChatOptions {

    private final Integer numCtx;

    private final Integer seed;

    private final Boolean think;

    private ModelJarsChatOptions(List<ToolCallback> toolCallbacks, Map<String, Object> toolContext, String model,
            Double frequencyPenalty, Integer maxTokens, Double presencePenalty, List<String> stopSequences,
            Double temperature, Integer topK, Double topP, Integer numCtx, Integer seed, Boolean think) {
        super(toolCallbacks, toolContext, model, frequencyPenalty, maxTokens, presencePenalty, stopSequences,
                temperature, topK, topP);
        this.numCtx = numCtx;
        this.seed = seed;
        this.think = think;
    }

    public static Builder builder() {
        return new Builder();
    }

    /** The window the model is opened with, in tokens; {@code null} when the request sets none. */
    public Integer getNumCtx() {
        return this.numCtx;
    }

    public Integer getSeed() {
        return this.seed;
    }

    /** Whether the reply may think before it answers; {@code null} keeps the template ModelJars opened the model on. */
    public Boolean getThink() {
        return this.think;
    }

    @Override
    public Builder mutate() {
        return builder().model(getModel())
            .frequencyPenalty(getFrequencyPenalty())
            .maxTokens(getMaxTokens())
            .presencePenalty(getPresencePenalty())
            .stopSequences(getStopSequences())
            .temperature(getTemperature())
            .topK(getTopK())
            .topP(getTopP())
            .toolCallbacks(getToolCallbacks())
            .toolContext(getToolContext())
            .numCtx(this.numCtx)
            .seed(this.seed)
            .think(this.think);
    }

    @Override
    public boolean equals(Object other) {
        // Spring AI's equals compares classes, so an other it finds equal is one of these.
        if (!super.equals(other)) {
            return false;
        }
        ModelJarsChatOptions that = (ModelJarsChatOptions) other;
        return Objects.equals(this.numCtx, that.numCtx) && Objects.equals(this.seed, that.seed)
                && Objects.equals(this.think, that.think);
    }

    @Override
    public int hashCode() {
        return Objects.hash(super.hashCode(), this.numCtx, this.seed, this.think);
    }

    /** Builds {@link ModelJarsChatOptions}; combined with another of its kind, it takes each value the other sets. */
    public static final class Builder extends DefaultToolCallingChatOptions.Builder<Builder> {

        private Integer numCtx;

        private Integer seed;

        private Boolean think;

        public Builder numCtx(Integer numCtx) {
            this.numCtx = numCtx;
            return this;
        }

        public Builder seed(Integer seed) {
            this.seed = seed;
            return this;
        }

        public Builder think(Boolean think) {
            this.think = think;
            return this;
        }

        @Override
        public Builder combineWith(ChatOptions.Builder<?> other) {
            super.combineWith(other);
            if (other instanceof Builder that) {
                if (that.numCtx != null) {
                    this.numCtx = that.numCtx;
                }
                if (that.seed != null) {
                    this.seed = that.seed;
                }
                if (that.think != null) {
                    this.think = that.think;
                }
            }
            return this;
        }

        @Override
        public ModelJarsChatOptions build() {
            return new ModelJarsChatOptions(this.toolCallbacks, this.toolContext, this.model, this.frequencyPenalty,
                    this.maxTokens, this.presencePenalty, this.stopSequences, this.temperature, this.topK, this.topP,
                    this.numCtx, this.seed, this.think);
        }
    }
}
