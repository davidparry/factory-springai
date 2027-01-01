package com.davidparry.factory.domain.agent;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ModelRoleTest {

    @Test
    void theJudgeIsAlwaysDeterministicNoMatterWhatIsConfigured() {
        assertThat(ModelRole.DECISION.resolveTemperature(0.9)).isZero();
        assertThat(ModelRole.DECISION.resolveTemperature(null)).isZero();
    }

    @Test
    void designHonoursItsConfiguredTemperature() {
        assertThat(ModelRole.DESIGN.resolveTemperature(0.7)).isEqualTo(0.7);
    }

    @Test
    void designFallsBackToAConservativeDefault() {
        assertThat(ModelRole.DESIGN.resolveTemperature(null)).isEqualTo(ModelRole.DEFAULT_DESIGN_TEMPERATURE);
    }

    @Test
    void reviewHonoursItsConfiguredTemperatureLikeDesign() {
        assertThat(ModelRole.REVIEW.resolveTemperature(0.7)).isEqualTo(0.7);
    }

    @Test
    void reviewFallsBackToTheSameDefaultAsDesign() {
        assertThat(ModelRole.REVIEW.resolveTemperature(null)).isEqualTo(ModelRole.DEFAULT_DESIGN_TEMPERATURE);
    }
}
