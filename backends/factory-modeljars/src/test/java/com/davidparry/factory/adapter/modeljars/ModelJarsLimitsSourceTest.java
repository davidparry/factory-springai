package com.davidparry.factory.adapter.modeljars;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.modeljars.ModelJarException;
import org.modeljars.ModelJarRegistry;

import com.davidparry.factory.adapter.llm.DiscoveredLimits;

import static com.davidparry.factory.adapter.modeljars.ModelJarsSupportTest.SMALLEST;
import static com.davidparry.factory.adapter.modeljars.ModelJarsSupportTest.SMALLEST_DIGEST;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ModelJarsLimitsSourceTest {

    private final ModelJarsLimitsSource source = new ModelJarsLimitsSource(ModelJarsCatalog.fromClasspath());

    @Test
    void theMarkerGivesTheWindowCapabilitiesCoordinateAndDigest() {
        DiscoveredLimits limits = this.source.discover(SMALLEST).orElseThrow();

        assertThat(limits.contextWindow()).isEqualTo(40960);
        assertThat(limits.maxOutputTokens()).as("ModelJars publishes no output limit").isNull();
        assertThat(limits.capabilities()).containsExactlyInAnyOrder("chat", "text-generation", "thinking");
        assertThat(limits.id()).isEqualTo(SMALLEST);
        assertThat(limits.digest()).isEqualTo(SMALLEST_DIGEST);
    }

    @Test
    void eachPackagedCandidateSwitchesThinkingAndListsWhetherItCallsTools() {
        assertThat(this.source.discover("org.modeljars.huggingface:unsloth.qwen3.5-4b-gguf.q4_k_m:3.5.0-q4_k_m.2"))
            .get()
            .satisfies(limits -> {
                assertThat(limits.contextWindow()).isEqualTo(262144);
                assertThat(limits.capabilities()).containsExactlyInAnyOrder("chat", "text-generation", "thinking");
                assertThat(limits.digest())
                    .isEqualTo("sha256:00fe7986ff5f6b463e62455821146049db6f9313603938a70800d1fb69ef11a4");
            });
        assertThat(this.source.discover("org.modeljars.huggingface:qwen.qwen3-8b-gguf.q4_k_m:3.0.0-q4_k_m.3"))
            .get()
            .satisfies(limits -> assertThat(limits.capabilities()).containsExactlyInAnyOrder("chat", "text-generation",
                    "thinking", "tool-calling"));
        assertThat(this.source.discover(ModelJarsChatModelTest.QWEN))
            .get()
            .satisfies(limits -> assertThat(limits.digest())
                .isEqualTo("sha256:061b54daade076b5d3362dac252678d17da8c68f07560be70818cace6590cb1a"));
    }

    @Test
    void aModelWhoseTemplatesCannotSwitchListsNoThinking() {
        ModelJarsLimitsSource llama = new ModelJarsLimitsSource(
                new ModelJarsCatalog(ModelJarRegistry.fromClasspath(), marker -> List.of("llama3")));
        ModelJarsLimitsSource unqualified = new ModelJarsLimitsSource(
                new ModelJarsCatalog(ModelJarRegistry.fromClasspath(), marker -> List.of()));

        assertThat(llama.discover(SMALLEST).orElseThrow().capabilities()).doesNotContain("thinking");
        assertThat(unqualified.discover(SMALLEST).orElseThrow().capabilities()).doesNotContain("thinking");
    }

    @Test
    void aNameWithoutAMarkerFailsAsModelJarsDoesForAMissingModel() {
        assertThatThrownBy(() -> this.source.discover("qwen3:4b-instruct-2507-q4_K_M"))
            .isInstanceOf(ModelJarException.class)
            .hasMessage(ModelJarsSupport.NOT_FOUND + "qwen3:4b-instruct-2507-q4_K_M");
    }
}
