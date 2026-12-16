package com.davidparry.factory.adapter.llm;

import java.time.Duration;
import java.time.Instant;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.agent.ModelRole;
import com.davidparry.factory.testsupport.MutableClock;

import static org.assertj.core.api.Assertions.assertThat;

class ModelHealthTest {

    private static final ResolvedModel CLAUDE = model(ModelProvider.ANTHROPIC, "claude-sonnet-5-5");

    private static final ResolvedModel HAIKU = model(ModelProvider.ANTHROPIC, "claude-haiku-5");

    private static final ResolvedModel CODER = model(ModelProvider.OLLAMA, "qwen3.6:35b-a3b-coding-mtp-q4_K_M");

    private final MutableClock clock = new MutableClock(Instant.parse("2026-10-30T12:00:00Z"));

    private final ModelHealth health = new ModelHealth(this.clock);

    @Test
    void aModelCoolsDownUntilItsTimeAndTheLongerCooldownWins() {
        this.health.coolDown(CLAUDE, Duration.ofSeconds(60), "rate-limited");
        this.health.coolDown(CLAUDE, Duration.ofSeconds(10), "timeout");

        assertThat(this.health.cooling(CLAUDE)).get().extracting(ModelHealth.Cooling::reason).isEqualTo("rate-limited");
        assertThat(this.health.cooling(HAIKU)).as("only that model").isEmpty();

        this.clock.advance(Duration.ofSeconds(61));

        assertThat(this.health.cooling(CLAUDE)).isEmpty();
    }

    @Test
    void aProviderCooldownCoversEveryModelOnItAndIsNewOnlyOncePerSpell() {
        assertThat(this.health.coolDown(ModelProvider.ANTHROPIC, Duration.ofMinutes(30), "unauthorized")).isTrue();
        assertThat(this.health.coolDown(ModelProvider.ANTHROPIC, Duration.ofMinutes(30), "unauthorized")).isFalse();

        assertThat(this.health.cooling(CLAUDE)).isPresent();
        assertThat(this.health.cooling(HAIKU)).isPresent();
        assertThat(this.health.cooling(CODER)).isEmpty();

        this.clock.advance(Duration.ofMinutes(31));

        assertThat(this.health.cooling(HAIKU)).isEmpty();
        assertThat(this.health.coolDown(ModelProvider.ANTHROPIC, Duration.ofMinutes(30), "unauthorized"))
                .as("a new spell is logged again").isTrue();
    }

    @Test
    void theCooldownThatEndsLastIsReported() {
        this.health.coolDown(CLAUDE, Duration.ofSeconds(60), "rate-limited");
        this.health.coolDown(ModelProvider.ANTHROPIC, Duration.ofMinutes(30), "unauthorized");

        assertThat(this.health.cooling(CLAUDE)).get().extracting(ModelHealth.Cooling::reason).isEqualTo("unauthorized");
    }

    @Test
    void aDroppedModelStaysOutWhateverTheClockSaysUntilItIsRestored() {
        this.health.drop(CLAUDE, "canary case ready-cited: the verdict was READY citing []");
        this.clock.advance(Duration.ofDays(2));

        assertThat(this.health.dropped(CLAUDE)).hasValue(new ModelHealth.Dropped(
                Instant.parse("2026-10-30T12:00:00Z"), "canary case ready-cited: the verdict was READY citing []"));
        assertThat(this.health.dropped(HAIKU)).as("only that model").isEmpty();
        assertThat(this.health.cooling(CLAUDE)).as("out, not cooling").isEmpty();

        this.health.restore(CLAUDE);
        this.health.restore(HAIKU);

        assertThat(this.health.dropped(CLAUDE)).isEmpty();
    }

    @Test
    void reportedHeadroomLastsUntilItsReset() {
        this.health.headroom(CLAUDE, 5000, Duration.ofSeconds(30));
        this.health.headroom(HAIKU, -20, Duration.ofSeconds(30));

        assertThat(this.health.headroom(CLAUDE)).hasValue(5000);
        assertThat(this.health.headroom(HAIKU)).hasValue(0);
        assertThat(this.health.headroom(CODER)).isEmpty();

        this.clock.advance(Duration.ofSeconds(31));

        assertThat(this.health.headroom(CLAUDE)).isEmpty();
    }

    static ResolvedModel model(ModelProvider provider, String name) {
        return new ResolvedModel(ModelRole.DESIGN, provider, name,
                StubCatalog.PROFILES.require("qwen3:4b-thinking-2507-q4_K_M"), 1024, null, null);
    }
}
