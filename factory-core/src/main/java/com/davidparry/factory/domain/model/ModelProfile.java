package com.davidparry.factory.domain.model;

import java.util.Objects;
import java.util.regex.Pattern;

/**
 * What one model can hold and accept, so an agent budgets its prompt against the model's real
 * window instead of assuming an unlimited one.
 *
 * <p>{@code contextWindow} is what the provider serves. {@code numCtx} is the window Ollama is told to
 * allocate for each request; the smaller of the two is the {@link #window()} a call may use.
 * {@code fillRatio} and {@code maxPromptTokens} cap how much of that window one call fills, because
 * answers degrade well before a window is full. With both set the tighter one wins; with neither,
 * half the window is usable. The cap covers the prompt and the output reserved for the answer.
 *
 * <p>{@code tokenMultiplier} corrects the local tokenizer for this model's own. Estimates are
 * multiplied by it, so a value above 1 keeps them pessimistic for a model whose tokenizer is not
 * public.
 *
 * <p>{@code inputUsdPerMtok} and {@code outputUsdPerMtok} are the list prices in US dollars per
 * million prompt and completion tokens, which is the same number as micro-dollars per token. Both
 * are set or neither; a model with neither is unpriced.
 *
 * <p>{@code cacheReadUsdPerMtok} prices prompt tokens read from the provider's prompt cache, and
 * {@code cacheWriteUsdPerMtok} and {@code cacheWriteLongUsdPerMtok} those written to it for its
 * default lifetime and for the longer one a request can ask for. They need the list prices too, and
 * one left out is the input price, as on a provider without a cache.
 *
 * <p>{@code digest} pins the build a model name must serve, as {@code sha256:} and 64 lowercase hex
 * digits: a registry can move a tag to another build, so the name alone does not say what answers.
 */
public record ModelProfile(String model, int contextWindow, int maxOutputTokens, Integer numCtx, Double fillRatio,
        Integer maxPromptTokens, double tokenMultiplier, boolean sampling, Thinking thinking,
        boolean nativeStructuredOutput, boolean deprecated, Double inputUsdPerMtok, Double outputUsdPerMtok,
        Double cacheReadUsdPerMtok, Double cacheWriteUsdPerMtok, Double cacheWriteLongUsdPerMtok, String digest) {

    public static final double DEFAULT_FILL_RATIO = 0.5;

    private static final Pattern DIGEST = Pattern.compile("sha256:[0-9a-f]{64}");

    public ModelProfile {
        if (model == null || model.isBlank()) {
            throw new IllegalArgumentException("A model profile needs a model id");
        }
        model = model.trim();
        requirePositive(model, "context-window", contextWindow);
        requirePositive(model, "max-output-tokens", maxOutputTokens);
        if (numCtx != null) {
            requirePositive(model, "num-ctx", numCtx);
            if (numCtx > contextWindow) {
                throw new IllegalArgumentException("Model profile '%s' pins num-ctx %d above its context-window %d"
                        .formatted(model, numCtx, contextWindow));
            }
        }
        if (fillRatio != null && !(fillRatio > 0 && fillRatio <= 1)) {
            throw new IllegalArgumentException(
                    "Model profile '%s' needs a fill-ratio above 0 and at most 1, not %s".formatted(model, fillRatio));
        }
        if (maxPromptTokens != null) {
            requirePositive(model, "max-prompt-tokens", maxPromptTokens);
        }
        if (!(tokenMultiplier > 0) || Double.isInfinite(tokenMultiplier)) {
            throw new IllegalArgumentException("Model profile '%s' needs a positive token-multiplier, not %s"
                    .formatted(model, tokenMultiplier));
        }
        Objects.requireNonNull(thinking, "thinking");
        if ((inputUsdPerMtok == null) != (outputUsdPerMtok == null)) {
            throw new IllegalArgumentException(
                    "Model profile '%s' needs both input-usd-per-mtok and output-usd-per-mtok, or neither"
                            .formatted(model));
        }
        requirePrice(model, "input-usd-per-mtok", inputUsdPerMtok);
        requirePrice(model, "output-usd-per-mtok", outputUsdPerMtok);
        requirePrice(model, "cache-read-usd-per-mtok", cacheReadUsdPerMtok);
        requirePrice(model, "cache-write-usd-per-mtok", cacheWriteUsdPerMtok);
        requirePrice(model, "cache-write-long-usd-per-mtok", cacheWriteLongUsdPerMtok);
        if (inputUsdPerMtok == null
                && (cacheReadUsdPerMtok != null || cacheWriteUsdPerMtok != null || cacheWriteLongUsdPerMtok != null)) {
            throw new IllegalArgumentException(
                    "Model profile '%s' prices its prompt cache, so it needs input-usd-per-mtok and output-usd-per-mtok too"
                            .formatted(model));
        }
        if (digest != null && !DIGEST.matcher(digest).matches()) {
            throw new IllegalArgumentException(
                    "Model profile '%s' needs a digest of sha256: and 64 lowercase hex digits, not '%s'"
                            .formatted(model, digest));
        }
    }

    private static void requirePositive(String model, String field, int value) {
        if (value < 1) {
            throw new IllegalArgumentException("Model profile '%s' needs a positive %s, not %d".formatted(model, field,
                    value));
        }
    }

    private static void requirePrice(String model, String field, Double price) {
        if (price != null && !(price >= 0 && Double.isFinite(price))) {
            throw new IllegalArgumentException("Model profile '%s' needs a price of 0 or more for %s, not %s"
                    .formatted(model, field, price));
        }
    }

    /** Whether the profile has prices, so its calls can be costed and it can carry a dollar budget. */
    public boolean priced() {
        return this.inputUsdPerMtok != null;
    }

    /**
     * Whether the cache has prices of its own: for what a call reads, and for what it writes for the
     * short lifetime or, with {@code longWrites}, the long one.
     */
    public boolean cachePriced(boolean longWrites) {
        return this.cacheReadUsdPerMtok != null
                && (longWrites ? this.cacheWriteLongUsdPerMtok : this.cacheWriteUsdPerMtok) != null;
    }

    /** What a call with these tokens costs in micro-dollars at the list prices; 0 when unpriced. */
    public long costMicros(PromptUsage prompt, long completionTokens) {
        if (!priced()) {
            return 0;
        }
        return Math.round(prompt.uncached() * this.inputUsdPerMtok
                + prompt.cacheRead() * orInput(this.cacheReadUsdPerMtok)
                + prompt.cacheWrite() * orInput(this.cacheWriteUsdPerMtok)
                + prompt.cacheWriteLong() * orInput(this.cacheWriteLongUsdPerMtok)
                + completionTokens * this.outputUsdPerMtok);
    }

    private double orInput(Double price) {
        return price != null ? price : this.inputUsdPerMtok;
    }

    /** The window one request may use: the provider's, or the smaller one pinned through num-ctx. */
    public int window() {
        return this.numCtx == null ? this.contextWindow : Math.min(this.contextWindow, this.numCtx);
    }

    /** Tokens one call may occupy, prompt and reserved output together. */
    public int usable() {
        double ratio = this.fillRatio != null ? this.fillRatio : (this.maxPromptTokens != null ? 1.0 : DEFAULT_FILL_RATIO);
        int byRatio = (int) Math.floor(window() * ratio);
        return this.maxPromptTokens == null ? byRatio : Math.min(byRatio, this.maxPromptTokens);
    }

    /** The same model with a different pinned window; {@code null} serves the provider's whole window. */
    public ModelProfile withNumCtx(Integer pinned) {
        return new ModelProfile(this.model, this.contextWindow, this.maxOutputTokens, pinned, this.fillRatio,
                this.maxPromptTokens, this.tokenMultiplier, this.sampling, this.thinking, this.nativeStructuredOutput,
                this.deprecated, this.inputUsdPerMtok, this.outputUsdPerMtok, this.cacheReadUsdPerMtok,
                this.cacheWriteUsdPerMtok, this.cacheWriteLongUsdPerMtok, this.digest);
    }

    public static Builder builder(String model) {
        return new Builder(model);
    }

    public static final class Builder {

        private final String model;

        private int contextWindow;

        private int maxOutputTokens;

        private Integer numCtx;

        private Double fillRatio;

        private Integer maxPromptTokens;

        private double tokenMultiplier = 1.0;

        private boolean sampling = true;

        private Thinking thinking = Thinking.NONE;

        private boolean nativeStructuredOutput;

        private boolean deprecated;

        private Double inputUsdPerMtok;

        private Double outputUsdPerMtok;

        private Double cacheReadUsdPerMtok;

        private Double cacheWriteUsdPerMtok;

        private Double cacheWriteLongUsdPerMtok;

        private String digest;

        private Builder(String model) {
            this.model = model;
        }

        public Builder contextWindow(int contextWindow) {
            this.contextWindow = contextWindow;
            return this;
        }

        public Builder maxOutputTokens(int maxOutputTokens) {
            this.maxOutputTokens = maxOutputTokens;
            return this;
        }

        public Builder numCtx(Integer numCtx) {
            this.numCtx = numCtx;
            return this;
        }

        public Builder fillRatio(Double fillRatio) {
            this.fillRatio = fillRatio;
            return this;
        }

        public Builder maxPromptTokens(Integer maxPromptTokens) {
            this.maxPromptTokens = maxPromptTokens;
            return this;
        }

        public Builder tokenMultiplier(double tokenMultiplier) {
            this.tokenMultiplier = tokenMultiplier;
            return this;
        }

        public Builder sampling(boolean sampling) {
            this.sampling = sampling;
            return this;
        }

        public Builder thinking(Thinking thinking) {
            this.thinking = thinking;
            return this;
        }

        public Builder nativeStructuredOutput(boolean nativeStructuredOutput) {
            this.nativeStructuredOutput = nativeStructuredOutput;
            return this;
        }

        public Builder deprecated(boolean deprecated) {
            this.deprecated = deprecated;
            return this;
        }

        public Builder prices(Double inputUsdPerMtok, Double outputUsdPerMtok) {
            this.inputUsdPerMtok = inputUsdPerMtok;
            this.outputUsdPerMtok = outputUsdPerMtok;
            return this;
        }

        public Builder cachePrices(Double readUsdPerMtok, Double writeUsdPerMtok, Double writeLongUsdPerMtok) {
            this.cacheReadUsdPerMtok = readUsdPerMtok;
            this.cacheWriteUsdPerMtok = writeUsdPerMtok;
            this.cacheWriteLongUsdPerMtok = writeLongUsdPerMtok;
            return this;
        }

        public Builder digest(String digest) {
            this.digest = digest;
            return this;
        }

        public ModelProfile build() {
            return new ModelProfile(this.model, this.contextWindow, this.maxOutputTokens, this.numCtx, this.fillRatio,
                    this.maxPromptTokens, this.tokenMultiplier, this.sampling, this.thinking,
                    this.nativeStructuredOutput, this.deprecated, this.inputUsdPerMtok, this.outputUsdPerMtok,
                    this.cacheReadUsdPerMtok, this.cacheWriteUsdPerMtok, this.cacheWriteLongUsdPerMtok, this.digest);
        }
    }
}
