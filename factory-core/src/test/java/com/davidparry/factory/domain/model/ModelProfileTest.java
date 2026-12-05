package com.davidparry.factory.domain.model;

import java.util.List;
import java.util.Locale;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class ModelProfileTest {

    @Test
    void thePinnedWindowCapsTheServedOne() {
        ModelProfile local = ModelProfile.builder("qwen3:4b-thinking-2507-q4_K_M").contextWindow(262144)
                .maxOutputTokens(32768).numCtx(32768).build();

        assertThat(local.window()).isEqualTo(32768);
        assertThat(local.withNumCtx(null).window()).isEqualTo(262144);
    }

    @Test
    void halfTheWindowIsUsableWhenNothingElseIsSaid() {
        ModelProfile local = ModelProfile.builder("qwen3:4b-thinking-2507-q4_K_M").contextWindow(262144)
                .maxOutputTokens(32768).numCtx(32768).build();

        assertThat(local.usable()).isEqualTo(16384);
    }

    @Test
    void aPromptCapAloneBoundsTheWholeWindow() {
        ModelProfile claude = ModelProfile.builder("claude-sonnet-5-5").contextWindow(1_000_000)
                .maxOutputTokens(128_000).maxPromptTokens(200_000).build();

        assertThat(claude.usable()).isEqualTo(200_000);
    }

    @Test
    void theTighterOfRatioAndCapWins() {
        ModelProfile both = ModelProfile.builder("m").contextWindow(100_000).maxOutputTokens(8000).fillRatio(0.3)
                .maxPromptTokens(50_000).build();
        ModelProfile capTighter = ModelProfile.builder("m").contextWindow(100_000).maxOutputTokens(8000).fillRatio(0.9)
                .maxPromptTokens(50_000).build();

        assertThat(both.usable()).isEqualTo(30_000);
        assertThat(capTighter.usable()).isEqualTo(50_000);
    }

    @Test
    void aCallIsCostedInMicroDollarsFromItsTokens() {
        ModelProfile claude = ModelProfile.builder("claude-sonnet-5-5").contextWindow(1_000_000)
                .maxOutputTokens(128_000).prices(2.00, 10.00).build();
        ModelProfile local = ModelProfile.builder("qwen3:4b-thinking-2507-q4_K_M").contextWindow(262144)
                .maxOutputTokens(32768).prices(0.0, 0.0).build();
        ModelProfile unpriced = ModelProfile.builder("m").contextWindow(10).maxOutputTokens(1).build();

        assertThat(claude.costMicros(PromptUsage.uncached(1000), 500)).as("1000 x $2 + 500 x $10 per million")
                .isEqualTo(7000);
        assertThat(claude.withNumCtx(null).costMicros(PromptUsage.uncached(1000), 500))
                .as("prices survive a new window").isEqualTo(7000);
        assertThat(local.priced()).isTrue();
        assertThat(local.costMicros(PromptUsage.uncached(1_000_000), 1_000_000)).isZero();
        assertThat(unpriced.priced()).isFalse();
        assertThat(unpriced.costMicros(PromptUsage.uncached(1_000_000), 1_000_000)).isZero();
    }

    @Test
    void eachPartOfAPromptIsCostedAtItsOwnPrice() {
        ModelProfile claude = ModelProfile.builder("claude-sonnet-5-5").contextWindow(1_000_000)
                .maxOutputTokens(128_000).prices(2.00, 10.00).cachePrices(0.10, 2.50, 4.00).build();

        assertThat(claude.costMicros(new PromptUsage(1000, 10_000, 2000, 500), 100))
                .as("1000 x $2 + 10000 x $0.10 + 2000 x $2.50 + 500 x $4 + 100 x $10 per million")
                .isEqualTo(2000 + 1000 + 5000 + 2000 + 1000);
        assertThat(claude.withNumCtx(null).costMicros(new PromptUsage(0, 10_000, 0, 0), 0))
                .as("cache prices survive a new window").isEqualTo(1000);
    }

    @Test
    void aCachePriceLeftOutIsTheInputPrice() {
        ModelProfile readsOnly = ModelProfile.builder("m").contextWindow(10).maxOutputTokens(1).prices(2.00, 10.00)
                .cachePrices(0.20, null, null).build();

        assertThat(readsOnly.costMicros(new PromptUsage(0, 1000, 1000, 1000), 0)).as("200 + 2000 + 2000")
                .isEqualTo(4200);
    }

    @Test
    void refusesCachePricesWithoutListPricesOrBelowNothing() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> ModelProfile.builder("m").contextWindow(10).maxOutputTokens(1)
                        .cachePrices(0.1, null, null).build())
                .withMessageContaining("prices its prompt cache")
                .withMessageContaining("input-usd-per-mtok");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> ModelProfile.builder("m").contextWindow(10).maxOutputTokens(1)
                        .cachePrices(null, 0.1, null).build())
                .withMessageContaining("prices its prompt cache");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> ModelProfile.builder("m").contextWindow(10).maxOutputTokens(1)
                        .cachePrices(null, null, 0.1).build())
                .withMessageContaining("prices its prompt cache");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> ModelProfile.builder("m").contextWindow(10).maxOutputTokens(1).prices(1.0, 1.0)
                        .cachePrices(null, -1.0, null).build())
                .withMessageContaining("cache-write-usd-per-mtok");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> ModelProfile.builder("m").contextWindow(10).maxOutputTokens(1).prices(1.0, 1.0)
                        .cachePrices(null, null, Double.POSITIVE_INFINITY).build())
                .withMessageContaining("cache-write-long-usd-per-mtok");
    }

    @Test
    void refusesHalfAPriceOrANegativeOne() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> ModelProfile.builder("m").contextWindow(10).maxOutputTokens(1).prices(1.0, null)
                        .build())
                .withMessageContaining("both input-usd-per-mtok and output-usd-per-mtok");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> ModelProfile.builder("m").contextWindow(10).maxOutputTokens(1).prices(1.0, -0.5)
                        .build())
                .withMessageContaining("output-usd-per-mtok");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> ModelProfile.builder("m").contextWindow(10).maxOutputTokens(1)
                        .prices(Double.NaN, 1.0).build())
                .withMessageContaining("input-usd-per-mtok");
    }

    @Test
    void aBuildIsPinnedByItsWholeSha256() {
        String hex = "0edcdef34593eac1aa2be9c7d06c432dcf81945adca5eca2f27662c18f168ba0";

        assertThat(ModelProfile.builder("m").contextWindow(10).maxOutputTokens(1).digest("sha256:" + hex).build()
                .digest()).isEqualTo("sha256:" + hex);
        assertThat(ModelProfile.builder("m").contextWindow(10).maxOutputTokens(1).build().digest()).isNull();
        for (String loose : List.of(hex, "sha256:" + hex.substring(0, 12), "sha256:" + hex.toUpperCase(Locale.ROOT),
                "sha256:" + hex + "0", " sha256:" + hex)) {
            assertThatIllegalArgumentException()
                    .isThrownBy(() -> ModelProfile.builder("m").contextWindow(10).maxOutputTokens(1).digest(loose)
                            .build())
                    .as(loose)
                    .withMessageContaining("sha256: and 64 lowercase hex digits");
        }
    }

    @Test
    void refusesAPinnedWindowLargerThanTheModelServes() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> ModelProfile.builder("qwen3:4b-thinking-2507-q4_K_M").contextWindow(4096)
                        .maxOutputTokens(1024).numCtx(8192).build())
                .withMessageContaining("qwen3:4b-thinking-2507-q4_K_M")
                .withMessageContaining("num-ctx 8192");
    }

    @Test
    void refusesNonsenseLimits() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> ModelProfile.builder("m").contextWindow(0).maxOutputTokens(1).build())
                .withMessageContaining("context-window");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> ModelProfile.builder("m").contextWindow(10).maxOutputTokens(0).build())
                .withMessageContaining("max-output-tokens");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> ModelProfile.builder("m").contextWindow(10).maxOutputTokens(1).fillRatio(1.5).build())
                .withMessageContaining("fill-ratio");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> ModelProfile.builder("m").contextWindow(10).maxOutputTokens(1).maxPromptTokens(0)
                        .build())
                .withMessageContaining("max-prompt-tokens");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> ModelProfile.builder("m").contextWindow(10).maxOutputTokens(1).tokenMultiplier(0)
                        .build())
                .withMessageContaining("token-multiplier");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> ModelProfile.builder(" ").contextWindow(10).maxOutputTokens(1).build())
                .withMessageContaining("model id");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> ModelProfile.builder(null).contextWindow(10).maxOutputTokens(1).build())
                .withMessageContaining("model id");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> ModelProfile.builder("m").contextWindow(10).maxOutputTokens(1).fillRatio(0.0).build())
                .withMessageContaining("fill-ratio");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> ModelProfile.builder("m").contextWindow(10).maxOutputTokens(1)
                        .tokenMultiplier(Double.POSITIVE_INFINITY).build())
                .withMessageContaining("token-multiplier");
    }

    @Test
    void aProfileCanSayItsProviderHasDeprecatedTheModel() {
        assertThat(ModelProfile.builder("m").contextWindow(10).maxOutputTokens(1).deprecated(true).build().deprecated())
                .isTrue();
        assertThat(ModelProfile.builder("m").contextWindow(10).maxOutputTokens(1).build().deprecated()).isFalse();
    }
}
