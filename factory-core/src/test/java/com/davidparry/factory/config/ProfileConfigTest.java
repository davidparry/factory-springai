package com.davidparry.factory.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.CompiledProfile;

import static org.assertj.core.api.Assertions.assertThat;

class ProfileConfigTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withUserConfiguration(ProfileConfig.class);

    @Test
    void withoutTheSettingEveryPackIsComposedWithNoProfile() {
        this.runner.run(context -> assertThat(context.getBean(CompiledProfile.class)).isEqualTo(CompiledProfile.empty()));
    }

    @Test
    void withTheSettingThePacksAreComposedWithTheFactorysDefaults() {
        this.runner.withPropertyValues(ProfileConfig.PROFILES + "=true").run(context -> {
            CompiledProfile profile = context.getBean(CompiledProfile.class);

            assertThat(profile.rules()).hasSize(12);
            assertThat(profile.instructionsFor(AgentId.DESIGN_TECHNICAL)).isEmpty();
        });
    }

    @Test
    void aNamedProjectLaysItsOverlayOnTheDefaults() {
        this.runner.withPropertyValues(ProfileConfig.PROFILES + "=true", ProfileConfig.PROJECT + "=ledger")
                .run(context -> assertThat(context.getBean(CompiledProfile.class).instructionsFor(AgentId.DESIGN_TECHNICAL))
                        .startsWith("## Profile\n- Required: State every amount in minor units"));
    }

    @Test
    void aProjectWithoutAnOverlayStopsStartup() {
        this.runner.withPropertyValues(ProfileConfig.PROFILES + "=true", ProfileConfig.PROJECT + "=billing")
                .run(context -> assertThat(context).hasFailed().getFailure().rootCause()
                        .hasMessage("No profile at classpath:profiles/projects/billing.yml"));
    }
}
