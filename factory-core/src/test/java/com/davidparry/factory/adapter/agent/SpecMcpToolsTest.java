package com.davidparry.factory.adapter.agent;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.agent.AgentId;

import static org.assertj.core.api.Assertions.assertThat;

class SpecMcpToolsTest {

    @Test
    void theRequirementsChatGetsTheCatalogToolsAndNothingThatRunsACommand() {
        assertThat(SpecMcpTools.attach(AgentId.READINESS, "validate_spec")).isTrue();
        assertThat(SpecMcpTools.attach(AgentId.READINESS, "requirement_ask")).isTrue();
        assertThat(SpecMcpTools.attach(AgentId.READINESS, "requirement_create")).isTrue();
        assertThat(SpecMcpTools.attach(AgentId.READINESS, "command_run")).isFalse();
        assertThat(SpecMcpTools.attach(AgentId.READINESS, "run_tests")).isFalse();
        assertThat(SpecMcpTools.attach(new AgentId("design.components"), "validate_spec")).isFalse();
        assertThat(SpecMcpTools.attach(new AgentId("design.components"), "lookup")).isTrue();
    }

    @Test
    void theGitServerStaysOffEveryAgent() {
        for (AgentId agent : List.of(AgentId.READINESS, AgentId.CLARIFICATION, AgentId.DESIGN_COMPONENTS,
                AgentId.IMPROVEMENT_DRAFT)) {
            for (String tool : SpecMcpTools.GIT) {
                assertThat(SpecMcpTools.attach(agent, tool)).isFalse();
            }
        }
    }
}
