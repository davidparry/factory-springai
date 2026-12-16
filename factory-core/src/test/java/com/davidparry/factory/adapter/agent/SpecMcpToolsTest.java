package com.davidparry.factory.adapter.agent;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.agent.AgentId;

import static org.assertj.core.api.Assertions.assertThat;

class SpecMcpToolsTest {

    @Test
    void everyAgentThatWorksFromTheRequirementsGetsTheSpecServersTools() {
        for (AgentId agent : List.of(AgentId.REQUIREMENTS_CATALOG, AgentId.DESIGN_COMPONENTS,
                AgentId.DESIGN_RISKS, AgentId.DESIGN_TASK_PLAN, AgentId.TRACEABILITY, AgentId.DESIGN_TECHNICAL)) {
            for (String tool : SpecMcpTools.SPEC) {
                assertThat(SpecMcpTools.attach(agent, tool)).as(agent + " gets " + tool).isTrue();
            }
        }
        for (AgentId agent : List.of(AgentId.READINESS, AgentId.ARCHITECTURE_SURVEY)) {
            for (String tool : SpecMcpTools.SPEC) {
                assertThat(SpecMcpTools.attach(agent, tool)).as(agent + " gets no " + tool).isFalse();
            }
        }
    }

    @Test
    void onlyAnAgentWithoutTheSpecToolsCanRunACommand() {
        for (AgentId agent : List.of(AgentId.REQUIREMENTS_CATALOG, AgentId.CLARIFICATION, AgentId.DESIGN_COMPONENTS,
                AgentId.DESIGN_RISKS, AgentId.DESIGN_TASK_PLAN, AgentId.TRACEABILITY, AgentId.DESIGN_TECHNICAL)) {
            assertThat(SpecMcpTools.attach(agent, SpecMcpTools.COMMAND)).as(agent + " runs no command").isFalse();
        }
        assertThat(SpecMcpTools.attach(AgentId.ARCHITECTURE_SURVEY, SpecMcpTools.COMMAND)).isTrue();
        assertThat(SpecMcpTools.attach(AgentId.READINESS, SpecMcpTools.COMMAND)).isTrue();
    }

    @Test
    void nothingThatRunsOrGeneratesCodeIsGivenToAnyAgent() {
        for (String tool : List.of("run_tests", "command_run", "get_tdd_state", "start_refactor", "project_root",
                "project_inspect", "feature_create", "scenario_add", "scenario_update", "scenario_delete",
                "step_definitions_find", "step_definition_create", "unit_test_create", "git_diff")) {
            assertThat(SpecMcpTools.attach(AgentId.REQUIREMENTS_CATALOG, tool)).as(tool).isFalse();
            assertThat(SpecMcpTools.attach(AgentId.DESIGN_COMPONENTS, tool)).as(tool).isFalse();
            assertThat(SpecMcpTools.spec(tool)).as(tool + " is not a spec tool").isFalse();
        }
    }

    @Test
    void theFactorysOwnIncludeIsGivenToNoAgent() {
        for (AgentId agent : List.of(AgentId.REQUIREMENTS_CATALOG, AgentId.DESIGN_TECHNICAL, AgentId.READINESS,
                AgentId.ARCHITECTURE_SURVEY)) {
            assertThat(SpecMcpTools.attach(agent, "include_add")).as(agent.value()).isFalse();
        }
        assertThat(SpecMcpTools.spec("include_add")).isFalse();
    }

    @Test
    void theGitServerStaysOffEveryAgent() {
        for (AgentId agent : List.of(AgentId.READINESS, AgentId.REQUIREMENTS_CATALOG, AgentId.CLARIFICATION,
                AgentId.DESIGN_COMPONENTS, AgentId.IMPROVEMENT_DRAFT)) {
            for (String tool : SpecMcpTools.GIT) {
                assertThat(SpecMcpTools.attach(agent, tool)).isFalse();
            }
            for (String tool : SpecMcpTools.CLIENT) {
                assertThat(SpecMcpTools.attach(agent, tool)).isEqualTo(AgentId.READINESS.equals(agent));
            }
        }
    }

    @Test
    void aToolFromAnyOtherServerIsLeftAsItIs() {
        assertThat(SpecMcpTools.attach(new AgentId("design.components"), "lookup")).isTrue();
    }
}
