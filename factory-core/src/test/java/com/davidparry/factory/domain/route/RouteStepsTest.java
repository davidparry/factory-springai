package com.davidparry.factory.domain.route;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.agent.AgentId;

import static org.assertj.core.api.Assertions.assertThat;

class RouteStepsTest {

    @Test
    void aSecurityCheckpointMayFollowOrPrecedeAnyStep() {
        assertThat(RouteSteps.needs(AgentId.ARCHITECTURE_SURVEY)).isEqualTo(AgentId.ARCHITECTURE_SURVEY);
        assertThat(RouteSteps.needs(AgentId.READINESS)).isEqualTo(AgentId.ARCHITECTURE_SURVEY);
        assertThat(RouteSteps.allows(AgentId.SECURITY_REVIEW, AgentId.READINESS)).isTrue();
        assertThat(RouteSteps.allows(AgentId.ARCHITECTURE_SURVEY, AgentId.SECURITY_REVIEW)).isTrue();
        assertThat(RouteSteps.allows(AgentId.ARCHITECTURE_SURVEY, AgentId.READINESS)).isTrue();
        assertThat(RouteSteps.allows(AgentId.DEVELOPMENT_IMPLEMENT, AgentId.READINESS)).isFalse();
        assertThat(RouteSteps.allows(AgentId.ARCHITECTURE_REVIEW, AgentId.TESTS_UNIT)).isTrue();
        assertThat(RouteSteps.NAMES).contains(AgentId.SECURITY_REVIEW.value(), AgentId.ARCHITECTURE_SELECT.value());
    }
}
