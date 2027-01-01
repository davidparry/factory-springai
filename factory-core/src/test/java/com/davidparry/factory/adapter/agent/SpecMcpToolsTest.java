package com.davidparry.factory.adapter.agent;

import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.agent.AgentId;

import static org.assertj.core.api.Assertions.assertThat;

class SpecMcpToolsTest {

    @Test
    void everyAgentThatWorksFromTheRequirementsGetsTheSpecServersReads() {
        for (AgentId agent : List.of(AgentId.REQUIREMENTS_CATALOG, AgentId.DESIGN_COMPONENTS,
                AgentId.DESIGN_RISKS, AgentId.DESIGN_TASK_PLAN, AgentId.TRACEABILITY, AgentId.DESIGN_TECHNICAL)) {
            for (String tool : SpecMcpTools.SPEC_READS) {
                assertThat(SpecMcpTools.attach(agent, tool)).as(agent + " gets " + tool).isTrue();
            }
            for (String tool : SpecMcpTools.SPEC_WRITES) {
                assertThat(SpecMcpTools.attach(agent, tool)).as(agent + " gets no " + tool).isFalse();
            }
        }
        for (AgentId agent : List.of(AgentId.READINESS, AgentId.ARCHITECTURE_SURVEY)) {
            for (String tool : SpecMcpTools.SPEC) {
                assertThat(SpecMcpTools.attach(agent, tool)).as(agent + " gets no " + tool).isFalse();
            }
        }
    }

    @Test
    void noAgentRunsACommand() {
        for (AgentId agent : List.of(AgentId.REQUIREMENTS_CATALOG, AgentId.CLARIFICATION, AgentId.DESIGN_COMPONENTS,
                AgentId.DESIGN_RISKS, AgentId.DESIGN_TASK_PLAN, AgentId.TRACEABILITY, AgentId.DESIGN_TECHNICAL,
                AgentId.ARCHITECTURE_SURVEY, AgentId.READINESS)) {
            assertThat(SpecMcpTools.attach(agent, SpecMcpTools.COMMAND)).as(agent + " runs no command").isFalse();
            assertThat(SpecMcpTools.attach(agent, SpecMcpTools.COMMAND, List.of(SpecMcpTools.COMMAND)))
                    .as(agent + " runs no command even when the pack lists it").isFalse();
        }
    }

    @Test
    void nothingThatWritesTestsOrRunsOrGeneratesCodeIsGivenToAnyAgent() {
        for (String tool : List.of("run_tests", "command_run", "start_refactor", "test_setup_apply", "feature_create",
                "scenario_add", "scenario_update", "scenario_delete", "test_source_write", "stub_write",
                "stub_methods_add", "step_definition_create", "unit_test_create", "git_diff")) {
            for (AgentId agent : List.of(AgentId.REQUIREMENTS_CATALOG, AgentId.DESIGN_COMPONENTS, AgentId.TESTS_SETUP,
                    AgentId.TESTS_SCENARIOS, AgentId.TESTS_UNIT, AgentId.ARCHITECTURE_REVIEW,
                    AgentId.ARCHITECTURE_DESIGN_REVIEW)) {
                assertThat(SpecMcpTools.attach(agent, tool)).as(agent + " gets no " + tool).isFalse();
                assertThat(SpecMcpTools.attach(agent, tool, List.of(tool)))
                        .as(agent + " gets no " + tool + " even when listed").isFalse();
            }
            assertThat(SpecMcpTools.spec(tool)).as(tool + " is not a spec tool").isFalse();
        }
    }

    @Test
    void theTestingAgentsAndTheReviewsReadTheRequirementsAndTheProjectAndWriteNeither() {
        for (AgentId agent : List.of(AgentId.TESTS_SETUP, AgentId.TESTS_SCENARIOS, AgentId.TESTS_UNIT,
                AgentId.ARCHITECTURE_REVIEW, AgentId.ARCHITECTURE_DESIGN_REVIEW)) {
            for (String tool : SpecMcpTools.SPEC_READS) {
                assertThat(SpecMcpTools.attach(agent, tool)).as(agent + " gets " + tool).isTrue();
            }
            for (String tool : SpecMcpTools.PROJECT_READS) {
                assertThat(SpecMcpTools.attach(agent, tool)).as(agent + " gets " + tool).isTrue();
            }
            for (String tool : SpecMcpTools.SPEC_WRITES) {
                assertThat(SpecMcpTools.attach(agent, tool)).as(agent + " gets no " + tool).isFalse();
            }
            assertThat(SpecMcpTools.attach(agent, SpecMcpTools.COMMAND)).as(agent + " runs no command").isFalse();
        }
        assertThat(SpecMcpTools.SPEC_WRITES).contains("requirement_mark_implemented");
    }

    @Test
    void onlyTheTestingAgentsAndTheReviewsReadTheProject() {
        for (String tool : SpecMcpTools.PROJECT_READS) {
            for (AgentId agent : List.of(AgentId.REQUIREMENTS_CATALOG, AgentId.DESIGN_TECHNICAL, AgentId.READINESS,
                    AgentId.ARCHITECTURE_SURVEY)) {
                assertThat(SpecMcpTools.attach(agent, tool)).as(agent + " gets no " + tool).isFalse();
            }
            assertThat(SpecMcpTools.spec(tool)).as(tool + " comes from a checkout's spec server").isTrue();
        }
        assertThat(SpecMcpTools.PROJECT_READS).containsExactlyInAnyOrder("project_root", "project_inspect",
                "step_definitions_find", "get_tdd_state");
        assertThat(SpecMcpTools.SPEC).containsExactlyInAnyOrderElementsOf(
                Stream.concat(SpecMcpTools.SPEC_READS.stream(), SpecMcpTools.SPEC_WRITES.stream()).toList());
    }

    @Test
    void onlyTheUnitStepAndTheReviewsReadTheSourceCode() {
        for (String tool : SpecMcpTools.SOURCE_READS) {
            assertThat(SpecMcpTools.attach(AgentId.TESTS_UNIT, tool)).as("tests.unit gets " + tool).isTrue();
            assertThat(SpecMcpTools.attach(AgentId.ARCHITECTURE_REVIEW, tool)).as("the review gets " + tool).isTrue();
            assertThat(SpecMcpTools.attach(AgentId.ARCHITECTURE_DESIGN_REVIEW, tool))
                    .as("the design review gets " + tool).isTrue();
            for (AgentId agent : List.of(AgentId.TESTS_SETUP, AgentId.TESTS_SCENARIOS, AgentId.REQUIREMENTS_CATALOG,
                    AgentId.DESIGN_COMPONENTS, AgentId.DESIGN_TASK_PLAN, AgentId.DESIGN_TECHNICAL, AgentId.READINESS,
                    AgentId.ARCHITECTURE_SURVEY)) {
                assertThat(SpecMcpTools.attach(agent, tool)).as(agent + " gets no " + tool).isFalse();
            }
            assertThat(SpecMcpTools.spec(tool)).as(tool + " comes from a checkout's spec server").isTrue();
        }
        assertThat(SpecMcpTools.SOURCE_READS).containsExactlyInAnyOrder("source_outline", "source_read");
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
                assertThat(SpecMcpTools.attach(agent, tool, List.of(tool))).isFalse();
            }
            for (String tool : SpecMcpTools.CLIENT) {
                assertThat(SpecMcpTools.attach(agent, tool)).isEqualTo(AgentId.READINESS.equals(agent));
            }
        }
    }

    @Test
    void anUnknownToolIsDeniedUnlessThePackListsIt() {
        assertThat(SpecMcpTools.attach(new AgentId("design.components"), "lookup")).isFalse();
        assertThat(SpecMcpTools.attach(new AgentId("design.components"), "lookup", null)).isFalse();
        assertThat(SpecMcpTools.attach(new AgentId("design.components"), "lookup", List.of("lookup"))).isTrue();
        assertThat(SpecMcpTools.attach(new AgentId("design.components"), "lookup", List.of("other"))).isFalse();
        assertThat(SpecMcpTools.attach(AgentId.REQUIREMENTS_CATALOG, "requirement_create",
                List.of("requirement_create"))).isFalse();
        assertThat(SpecMcpTools.attach(AgentId.DEVELOPMENT_IMPLEMENT, "lookup", List.of("lookup"))).isFalse();
        assertThat(SpecMcpTools.attach(AgentId.DEVELOPMENT_VALIDATE, "lookup", List.of("lookup"))).isFalse();
    }

    @Test
    void deliveryAllowsOnlyScopedReadsAndTheDecisionAndBuildGetNoTools() {
        List<String> reads = Stream.of(SpecMcpTools.SPEC_READS, SpecMcpTools.PROJECT_READS, SpecMcpTools.SOURCE_READS)
                .flatMap(Set::stream).toList();
        List<String> refused = Stream.of(SpecMcpTools.SPEC_WRITES, SpecMcpTools.GIT, SpecMcpTools.CLIENT,
                Set.of(SpecMcpTools.COMMAND, "command_run", "run_tests", "git_diff", "scenario_update",
                        "test_source_write", "unknown_tool"))
                .flatMap(Set::stream).toList();
        for (AgentId reader : List.of(AgentId.DEVELOPMENT_IMPLEMENT, AgentId.ARCHITECTURE_DELIVERY_REVIEW)) {
            assertThat(reads).allMatch(tool -> SpecMcpTools.attach(reader, tool));
            assertThat(refused).noneMatch(tool -> SpecMcpTools.attach(reader, tool));
        }
        for (AgentId agent : List.of(AgentId.DEVELOPMENT_VALIDATE, AgentId.BUILD_CHECK)) {
            assertThat(reads).noneMatch(tool -> SpecMcpTools.attach(agent, tool));
            assertThat(refused).noneMatch(tool -> SpecMcpTools.attach(agent, tool));
        }
    }

    @Test
    void securityReviewGetsTheDeliveryReadsAndTheScanAndTheJudgesGetNone() {
        List<String> reads = Stream.of(SpecMcpTools.SPEC_READS, SpecMcpTools.PROJECT_READS, SpecMcpTools.SOURCE_READS)
                .flatMap(Set::stream).toList();
        assertThat(reads).allMatch(tool -> SpecMcpTools.attach(AgentId.SECURITY_REVIEW, tool));
        assertThat(SpecMcpTools.attach(AgentId.SECURITY_REVIEW, SpecMcpTools.SECURITY_INSPECT)).isTrue();
        assertThat(SpecMcpTools.spec(SpecMcpTools.SECURITY_INSPECT)).isTrue();
        for (AgentId agent : List.of(AgentId.ARCHITECTURE_DELIVERY_REVIEW, AgentId.DEVELOPMENT_IMPLEMENT,
                AgentId.ARCHITECTURE_REVIEW, AgentId.READINESS, AgentId.QUALITY_JUDGE, AgentId.ARCHITECTURE_SELECT)) {
            assertThat(SpecMcpTools.attach(agent, SpecMcpTools.SECURITY_INSPECT)).as(agent.value()).isFalse();
            assertThat(SpecMcpTools.attach(agent, SpecMcpTools.SECURITY_INSPECT, List.of(SpecMcpTools.SECURITY_INSPECT)))
                    .as(agent + " listed").isFalse();
        }
        for (AgentId agent : List.of(AgentId.QUALITY_JUDGE, AgentId.ARCHITECTURE_SELECT)) {
            assertThat(reads).noneMatch(tool -> SpecMcpTools.attach(agent, tool));
            assertThat(SpecMcpTools.attach(agent, "lookup", List.of("lookup"))).isFalse();
        }
    }
}
