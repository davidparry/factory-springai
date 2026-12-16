package com.davidparry.factory.config;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.DefaultResourceLoader;

import com.davidparry.factory.adapter.agent.CanarySettings;
import com.davidparry.factory.adapter.agent.CanarySignals;
import com.davidparry.factory.adapter.agent.ClasspathAgentPackLoader;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentPack;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.testsupport.MutableClock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

class CanaryConfigTest {

    @Test
    void theCanaryIsOffAndKeepsEachDefaultThatIsLeftOut() {
        CanaryProperties unset = new CanaryProperties(false, null, null, null, null, null, null);
        CanaryProperties set = new CanaryProperties(true, 500L, Duration.ofMinutes(5), Duration.ofMinutes(20), 2,
                Duration.ofMinutes(3), Duration.ofSeconds(30));

        assertThat(unset.toSettings()).isEqualTo(CanarySettings.defaults());
        assertThat(set.toSettings()).isEqualTo(new CanarySettings(500, Duration.ofMinutes(5), Duration.ofMinutes(20),
                2, Duration.ofMinutes(3), Duration.ofSeconds(30)));
    }

    @Test
    void theSignalsSpikeAtTheConfiguredCount() {
        CanarySignals signals = new CanaryConfig().canarySignals(new CanaryProperties(false, null, null, null, 1,
                null, null), new MutableClock(Instant.parse("2026-12-13T10:00:00Z")));

        signals.guardrailViolated(AgentId.READINESS, "tiny-model", ReasonCode.SCHEMA_INVALID);

        assertThat(signals.takeSpike("tiny-model")).isTrue();
    }

    @Test
    void theCasesAreReplayedThroughTheReadinessPack() {
        List<AgentPack> packs = new ClasspathAgentPackLoader(new DefaultResourceLoader()).load();
        List<AgentPack> others = packs.stream().filter(pack -> !pack.id().equals(AgentId.READINESS)).toList();

        assertThat(CanaryConfig.readiness(packs).id()).isEqualTo(AgentId.READINESS);
        assertThat(others).isNotEmpty();
        assertThatIllegalStateException().isThrownBy(() -> CanaryConfig.readiness(others))
                .withMessage("The canary replays the golden set through agent pack 'readiness', which is missing");
    }
}
