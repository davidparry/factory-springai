package com.davidparry.factory.adapter.llm;

import java.io.IOException;
import java.io.InputStream;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.AbstractResource;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.DefaultResourceLoader;

import com.davidparry.factory.domain.model.ModelProfile;
import com.davidparry.factory.domain.model.PromptUsage;
import com.davidparry.factory.domain.model.Thinking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

class ModelProfilesTest {

    private static final String THINKING_BUILD =
            "sha256:359d7dd4bcdab3d86b87d73ac27966f4dbb9f5efdfcc75d34a8764a09474fae7";

    private static ModelProfiles seeds() {
        return ModelProfiles.load(new DefaultResourceLoader().getResource(ModelProfiles.SEEDS), Map.of());
    }

    @Test
    void theSeedsDescribeEveryConfiguredModel() {
        ModelProfiles profiles = seeds();

        assertThat(profiles.models()).contains("claude-sonnet-5-5", "gpt-6.1-sol",
                "qwen3:4b-thinking-2507-q4_K_M", "qwen3:4b-instruct-2507-q4_K_M");
        ModelProfile claude = profiles.require("claude-sonnet-5-5");
        assertThat(claude.sampling()).as("Sonnet 5.5 rejects temperature").isFalse();
        assertThat(claude.thinking()).isEqualTo(Thinking.ADAPTIVE);
        assertThat(claude.usable()).isEqualTo(200_000);
        assertThat(profiles.require("qwen3:4b-thinking-2507-q4_K_M").window()).isEqualTo(32768);
        ModelProfile sol = profiles.require("gpt-6.1-sol");
        assertThat(sol.deprecated()).isFalse();
        assertThat(sol.sampling()).as("GPT-6.1 Sol rejects temperature while it reasons").isFalse();
        assertThat(sol.thinking()).isEqualTo(Thinking.ALWAYS);
        assertThat(sol.usable()).as("the long-context price starts above this").isEqualTo(272_000);
    }

    @Test
    void theSeedsPriceEveryModelAndTheLocalOnesAreFree() {
        ModelProfiles profiles = seeds();

        assertThat(profiles.models()).allSatisfy(model -> assertThat(profiles.require(model).priced()).as(model)
                .isTrue());
        assertThat(profiles.require("claude-sonnet-5-5").costMicros(PromptUsage.uncached(1_000_000), 100_000))
                .as("$2 + $1").isEqualTo(3_000_000);
        assertThat(profiles.require("gpt-6.1-sol").costMicros(PromptUsage.uncached(1_000_000), 1_000_000))
                .as("$2 + $10").isEqualTo(12_000_000);
        assertThat(profiles.require("qwen3:4b-thinking-2507-q4_K_M")
                .costMicros(new PromptUsage(1_000_000, 1_000_000, 1_000_000, 1_000_000), 1_000_000)).isZero();
    }

    @Test
    void theSeedsPriceTheCacheOfEveryCloudModel() {
        ModelProfiles profiles = seeds();
        PromptUsage million = new PromptUsage(0, 1_000_000, 0, 0);

        assertThat(profiles.require("claude-sonnet-5-5").costMicros(million, 0)).as("reads at 0.05 times $2")
                .isEqualTo(100_000);
        assertThat(profiles.require("claude-sonnet-5-5").costMicros(new PromptUsage(0, 0, 1_000_000, 1_000_000), 0))
                .as("$2.50 for five minutes and $4 for the hour").isEqualTo(6_500_000);
        assertThat(profiles.require("gpt-6.1-sol").costMicros(million, 0)).isEqualTo(100_000);
        assertThat(profiles.require("gpt-6.1-sol").costMicros(new PromptUsage(0, 0, 1_000_000, 0), 0))
                .isEqualTo(2_500_000);
    }

    @Test
    void anOverrideCanRepriceOneSideOfAModel() {
        ModelProfileOverride dearer = new ModelProfileOverride(null, null, null, null, null, null, null, null, null,
                null, null, 15.0, null, null, null, null);

        ModelProfile claude = ModelProfiles.load(new DefaultResourceLoader().getResource(ModelProfiles.SEEDS),
                Map.of("claude-sonnet-5-5", dearer)).require("claude-sonnet-5-5");

        assertThat(claude.inputUsdPerMtok()).isEqualTo(2.00);
        assertThat(claude.outputUsdPerMtok()).isEqualTo(15.0);
    }

    @Test
    void anOverrideChangesOnlyTheFieldsItNames() {
        ModelProfileOverride wider = new ModelProfileOverride(null, null, 65536, null, null, null, null, null, null,
                null, null, null, null, null, null, null);

        ModelProfiles profiles = ModelProfiles.load(new DefaultResourceLoader().getResource(ModelProfiles.SEEDS),
                Map.of("qwen3:4b-thinking-2507-q4_K_M", wider));

        ModelProfile judge = profiles.require("qwen3:4b-thinking-2507-q4_K_M");
        assertThat(judge.numCtx()).isEqualTo(65536);
        assertThat(judge.contextWindow()).isEqualTo(262144);
        assertThat(judge.thinking()).isEqualTo(Thinking.ALWAYS);
        assertThat(judge.digest()).isEqualTo(THINKING_BUILD);
    }

    @Test
    void everyTaggedSeedPinsTheBuildItsTagServesToday() {
        ModelProfiles profiles = seeds();

        assertThat(profiles.models()).filteredOn(model -> model.contains(":")).isNotEmpty()
                .allSatisfy(model -> assertThat(profiles.require(model).digest()).as(model).isNotNull());
        assertThat(profiles.require("qwen3:4b-thinking-2507-q4_K_M").digest()).isEqualTo(THINKING_BUILD);
        assertThat(profiles.require("claude-sonnet-5-5").digest()).as("a snapshot id is its own pin").isNull();
    }

    @Test
    void anOverrideRepinsABuild() {
        String rebuilt = "sha256:" + "a".repeat(64);
        ModelProfileOverride repinned = new ModelProfileOverride(null, null, null, null, null, null, null, null, null,
                null, null, null, null, null, null, rebuilt);

        ModelProfile judge = ModelProfiles.load(new DefaultResourceLoader().getResource(ModelProfiles.SEEDS),
                Map.of("qwen3:4b-thinking-2507-q4_K_M", repinned)).require("qwen3:4b-thinking-2507-q4_K_M");

        assertThat(judge.digest()).isEqualTo(rebuilt);
        assertThat(judge.window()).isEqualTo(32768);
    }

    @Test
    void anUnseededModelMustBeDescribedInFull() {
        ModelProfileOverride partial = new ModelProfileOverride(null, null, 4096, null, null, null, null, null, null,
                null, null, null, null, null, null, null);

        assertThatIllegalStateException()
                .isThrownBy(() -> ModelProfiles.merge(Map.of(), Map.of("mystery:7b", partial)))
                .withMessageContaining("mystery:7b")
                .withMessageContaining("context-window and max-output-tokens");
    }

    @Test
    void aFullOverrideAddsAModel() {
        ModelProfileOverride full = new ModelProfileOverride(8192, 2048, null, 0.75, null, 1.1, false, Thinking.NONE,
                true, false, null, null, null, null, null, null);

        ModelProfile added = ModelProfiles.merge(Map.of(), Map.of("tiny", full)).require("tiny");

        assertThat(added.usable()).isEqualTo(6144);
        assertThat(added.sampling()).isFalse();
        assertThat(added.nativeStructuredOutput()).isTrue();
        assertThat(added.tokenMultiplier()).isEqualTo(1.1);
    }

    @Test
    void aModelWithoutAProfileNamesWhereToAddOne() {
        assertThatIllegalStateException().isThrownBy(() -> seeds().require("claude-opus-5-5"))
                .withMessageContaining("claude-opus-5-5")
                .withMessageContaining("factory.models.profiles");
    }

    @Test
    void refusesUnknownOrMistypedSeedKeys() {
        assertThatIllegalStateException()
                .isThrownBy(() -> ModelProfiles.load(yaml("m:\n  context-window: 10\n  max-output: 5\n"), Map.of()))
                .withMessageContaining("max-output");
        assertThatIllegalStateException()
                .isThrownBy(() -> ModelProfiles.load(yaml("m:\n  context-window: lots\n  max-output-tokens: 5\n"),
                        Map.of()))
                .withMessageContaining("context-window");
        assertThatIllegalStateException()
                .isThrownBy(() -> ModelProfiles.load(
                        yaml("m:\n  context-window: 10\n  max-output-tokens: 5\n  thinking: sometimes\n"), Map.of()))
                .withMessageContaining("thinking");
        assertThatIllegalStateException()
                .isThrownBy(() -> ModelProfiles.load(
                        yaml("m:\n  context-window: 10\n  max-output-tokens: 5\n  sampling: maybe\n"), Map.of()))
                .withMessageContaining("sampling");
        assertThatIllegalStateException()
                .isThrownBy(() -> ModelProfiles.load(
                        yaml("m:\n  context-window: 10\n  max-output-tokens: 5\n  fill-ratio: half\n"), Map.of()))
                .withMessageContaining("fill-ratio");
        assertThatIllegalStateException()
                .isThrownBy(() -> ModelProfiles.load(
                        yaml("m:\n  context-window: 10\n  max-output-tokens: 5\n  input-usd-per-mtok: cheap\n"),
                        Map.of()))
                .withMessageContaining("input-usd-per-mtok");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> ModelProfiles.load(
                        yaml("m:\n  context-window: 10\n  max-output-tokens: 5\n  digest: 12\n"), Map.of()))
                .withMessageContaining("digest of sha256:")
                .withMessageContaining("not '12'");
        assertThatIllegalStateException()
                .isThrownBy(() -> ModelProfiles.load(yaml("m:\n  context-window: 10\n  max-output-tokens: 2.5\n"),
                        Map.of()))
                .withMessageContaining("needs a whole number for max-output-tokens, not '2.5'");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> ModelProfiles.load(
                        yaml("m:\n  context-window: 10\n  max-output-tokens: 5\n  digest: 0edcdef34593\n"), Map.of()))
                .withMessageContaining("sha256:");
        assertThatIllegalStateException().isThrownBy(() -> ModelProfiles.load(yaml("m: 3\n"), Map.of()))
                .withMessageContaining("mapping");
        assertThatIllegalStateException().isThrownBy(() -> ModelProfiles.load(yaml("- m\n"), Map.of()))
                .withMessageContaining("mapping");
    }

    @Test
    void seedKeysAreRelaxedAsTheirOverridesAreAndAnEmptyEntryStillNeedsItsLimits() {
        ModelProfile relaxed = ModelProfiles.load(yaml("m:\n  context_window: 10\n  maxOutputTokens: 5\n"
                + "  thinking: Adaptive\n"), Map.of()).require("m");

        assertThat(relaxed.contextWindow()).isEqualTo(10);
        assertThat(relaxed.maxOutputTokens()).isEqualTo(5);
        assertThat(relaxed.thinking()).isEqualTo(Thinking.ADAPTIVE);
        assertThatIllegalStateException().isThrownBy(() -> ModelProfiles.load(yaml("m: {}\n"), Map.of()))
                .withMessageContaining("needs context-window and max-output-tokens");
        assertThatIllegalStateException()
                .isThrownBy(() -> ModelProfiles.load(yaml("m:\n  context-window: 10\n"), Map.of()))
                .as("a window without an output limit").withMessageContaining("needs context-window and max-output-tokens");
    }

    @Test
    void emptySeedsAreAllowedAndMissingOnesAreNot() {
        assertThat(ModelProfiles.load(yaml(""), Map.of()).models()).isEmpty();
        assertThatIllegalStateException()
                .isThrownBy(() -> ModelProfiles.load(new DefaultResourceLoader().getResource("classpath:nope.yml"),
                        Map.of()))
                .withMessageContaining("missing");
    }

    @Test
    void seedsThatCannotBeReadFailAndNoOverridesKeepsTheSeeds() {
        AbstractResource unreadable = new AbstractResource() {
            @Override
            public String getDescription() {
                return "unreadable seeds";
            }

            @Override
            public boolean exists() {
                return true;
            }

            @Override
            public InputStream getInputStream() throws IOException {
                throw new IOException("disk gone");
            }
        };

        assertThatIllegalStateException().isThrownBy(() -> ModelProfiles.load(unreadable, Map.of()))
                .withMessage("Failed to read model profile seeds unreadable seeds")
                .withCauseInstanceOf(IOException.class);
        assertThat(ModelProfiles.load(yaml("m:\n  context-window: 10\n  max-output-tokens: 5\n"), null).models())
                .containsExactly("m");
    }

    private static ByteArrayResource yaml(String text) {
        return new ByteArrayResource(text.getBytes(java.nio.charset.StandardCharsets.UTF_8)) {
            @Override
            public boolean exists() {
                return true;
            }
        };
    }
}
