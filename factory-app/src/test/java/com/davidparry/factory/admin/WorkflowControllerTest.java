package com.davidparry.factory.admin;

import java.time.Clock;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.DefaultResourceLoader;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import com.davidparry.factory.adapter.agent.AgentDirectory;
import com.davidparry.factory.adapter.agent.ClasspathAgentPackLoader;
import com.davidparry.factory.adapter.graph.WorkflowView;
import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AttemptContext;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.design.DesignReview;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.readiness.ArchitectureBrief;
import com.davidparry.factory.domain.readiness.ReadinessStatus;
import com.davidparry.factory.domain.readiness.ReadinessVerdict;
import com.davidparry.factory.domain.run.RunBoard;
import com.davidparry.factory.domain.run.RunLimits;
import com.davidparry.factory.domain.run.SessionIndex;
import com.davidparry.factory.testsupport.JsonFixtures;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** The workflow graph, one run's place on it, and the agent directory, over the admin API. */
class WorkflowControllerTest {

    private static final String STORY = "Must do X. AC-1: X happens.";

    private final JsonMapper json = JsonMapper.builder().build();

    private final InMemoryMemoryStore memory = new InMemoryMemoryStore(Clock.systemUTC());

    private final WorkId work = new WorkId("REQ-7");

    private final RunBoard board = new RunBoard(this.memory, JsonFixtures.codec(), this.work);

    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(controller())
            .setControllerAdvice(new AdminConfig.MissingPass())
            .setMessageConverters(new JacksonJsonHttpMessageConverter(JsonMapper.builder().build()))
            .addFilters(new AdminTokenFilter(new MockEnvironment()))
            .build();

    @Test
    void theListingCarriesTheGraphAndEverySessionOnIt() throws Exception {
        new SessionIndex(this.memory).bind("CL:01", this.work);
        post();

        JsonNode listing = body(this.mvc.perform(get("/api/admin/workflows")).andExpect(status().isOk()));

        JsonNode nodes = listing.get("shape").get("nodes");
        assertThat(nodes.get(0).get("id").asString()).isEqualTo("start");
        assertThat(nodes.get(1).get("kind").asString()).isEqualTo("step");
        assertThat(List.of(nodes.get(14).get("id").asString(), nodes.get(15).get("id").asString(),
                nodes.get(16).get("id").asString(), nodes.get(17).get("id").asString())).containsExactly(
                        "development.implement", "development.validate", "build.check", "architecture.delivery-review");
        assertThat(listing.get("shape").get("edges").get(0).get("label").asString()).isEqualTo("requirements posted");
        JsonNode session = listing.get("workflows").get(0);
        assertThat(session.get("work").asString()).isEqualTo("REQ-7");
        assertThat(session.get("clientId").asString()).isEqualTo("CL:01");
        assertThat(session.get("active").asString()).isEqualTo("architecture.survey");
        assertThat(session.get("activeState").asString()).isEqualTo("active");
        assertThat(session.get("done").asInt()).isZero();
        assertThat(session.get("steps").asInt()).isEqualTo(17);
    }

    @Test
    void oneWorkflowNamesTheNodeTheRunIsOnAndTheAttemptsBehindIt() throws Exception {
        post();
        this.board.recordSuccess(AttemptContext.first(StepKey.of(AgentId.ARCHITECTURE_SURVEY, 1)),
                AgentId.ARCHITECTURE_SURVEY, new ArchitectureBrief(""));
        this.board.recordSuccess(AttemptContext.first(StepKey.of(AgentId.READINESS, 1)), AgentId.READINESS,
                new ReadinessVerdict(ReadinessStatus.READY, 0.9, List.of(), List.of("AC-1"), "clear"));

        JsonNode workflow = body(this.mvc.perform(get("/api/admin/workflows/REQ-7")).andExpect(status().isOk()));

        assertThat(workflow.get("work").asString()).isEqualTo("REQ-7");
        assertThat(workflow.get("active").asString()).isEqualTo("requirements.catalog");
        assertThat(workflow.get("checkpoints").asInt()).isZero();
        JsonNode readiness = workflow.get("nodes").get(2);
        assertThat(readiness.get("id").asString()).isEqualTo("readiness");
        assertThat(readiness.get("state").asString()).isEqualTo("done");
        assertThat(readiness.get("attempts").get(0).get("step").asString()).isEqualTo("readiness#1");
        assertThat(readiness.get("attempts").get(0).get("result").asString()).isEqualTo("SUCCEEDED");
    }

    @Test
    void aReviewNodeCarriesItsRoundsAndEveryOtherNodeNone() throws Exception {
        post();
        this.board.recordSuccess(AttemptContext.first(StepKey.of(AgentId.ARCHITECTURE_DESIGN_REVIEW, 1)),
                AgentId.ARCHITECTURE_DESIGN_REVIEW, new DesignReview(DesignReview.REVISE, List.of(new DesignReview.Finding(
                        "component", "billing", "AC-1", "duplicates-existing", "The ledger already bills.",
                        "Bill on the ledger.")), false));

        JsonNode workflow = body(this.mvc.perform(get("/api/admin/workflows/REQ-7")).andExpect(status().isOk()));

        JsonNode round = node(workflow, "architecture.design-review").get("rounds").get(0);
        assertThat(round.get("round").asInt()).isEqualTo(1);
        assertThat(round.get("verdict").asString()).isEqualTo("revise");
        assertThat(round.get("last").asBoolean()).isFalse();
        assertThat(round.get("sentTo").asString()).isEqualTo("design.components");
        JsonNode finding = round.get("findings").get(0);
        assertThat(finding.get("target").asString()).isEqualTo("component");
        assertThat(finding.get("ref").asString()).isEqualTo("billing");
        assertThat(finding.get("requirementId").asString()).isEqualTo("AC-1");
        assertThat(finding.get("kind").asString()).isEqualTo("duplicates-existing");
        assertThat(finding.get("problem").asString()).isEqualTo("The ledger already bills.");
        assertThat(finding.get("change").asString()).isEqualTo("Bill on the ledger.");
        assertThat(node(workflow, "readiness").get("rounds")).isEmpty();
    }

    @Test
    void aWorkNobodyHasWrittenToIsNotFound() throws Exception {
        String refused = this.mvc.perform(get("/api/admin/workflows/REQ-nothing")).andExpect(status().isNotFound())
                .andReturn().getResponse().getContentAsString();

        assertThat(refused).contains("No workflow REQ-nothing");
    }

    @Test
    void theAgentsRouteCarriesEveryPackAndTheServersThisProcessIsConnectedTo() throws Exception {
        JsonNode directory = body(this.mvc.perform(get("/api/admin/workflows/agents")).andExpect(status().isOk()));

        assertThat(directory.get("servers")).as("the session command server is listed when no shared client is connected")
                .hasSize(1);
        assertThat(directory.get("servers").get(0).get("name").asString()).isEqualTo("factory-cli");
        assertThat(directory.get("servers").get(0).get("tools").get(0).asString()).isEqualTo("run_command");
        JsonNode readiness = agent(directory, "readiness");
        assertThat(readiness.get("mcpTools").get(0).asString()).isEqualTo("run_command");
        assertThat(agent(directory, "improvement.triage").get("mcpTools")).isEmpty();
        assertThat(readiness.get("modelRole").asString()).isEqualTo("decision");
        assertThat(readiness.get("skills").get(0).get("id").asString()).isEqualTo("ambiguity-default");
        assertThat(readiness.get("systemPrompt").asString()).isNotBlank();
        assertThat(readiness.get("improvement").asBoolean()).isFalse();
        assertThat(agent(directory, "improvement.triage").get("improvement").asBoolean()).isTrue();
    }

    @Test
    void theRoutesAreBehindTheAdminToken() throws Exception {
        MockEnvironment guarded = new MockEnvironment();
        guarded.setProperty("factory.admin.token", "secret");
        MockMvc gated = MockMvcBuilders.standaloneSetup(controller())
                .setMessageConverters(new JacksonJsonHttpMessageConverter(JsonMapper.builder().build()))
                .addFilters(new AdminTokenFilter(guarded))
                .build();

        gated.perform(get("/api/admin/workflows")).andExpect(status().isUnauthorized());
        gated.perform(get("/api/admin/workflows/agents")).andExpect(status().isUnauthorized());
        gated.perform(get("/api/admin/workflows").header("Authorization", "Bearer secret"))
                .andExpect(status().isOk());
    }

    private WorkflowController controller() {
        return new WorkflowController(new WorkflowView(this.memory, JsonFixtures.codec(), RunLimits.defaults()),
                new AgentDirectory(new ClasspathAgentPackLoader(new DefaultResourceLoader()), List.of(), List.of()));
    }

    private static JsonNode node(JsonNode workflow, String id) {
        for (JsonNode node : workflow.get("nodes")) {
            if (node.get("id").asString().equals(id)) {
                return node;
            }
        }
        throw new AssertionError("No node " + id + " in the workflow");
    }

    private static JsonNode agent(JsonNode directory, String id) {
        for (JsonNode agent : directory.get("agents")) {
            if (agent.get("id").asString().equals(id)) {
                return agent;
            }
        }
        throw new AssertionError("No agent " + id + " in the directory");
    }

    private JsonNode body(ResultActions actions) throws Exception {
        return this.json.readTree(actions.andReturn().getResponse().getContentAsString());
    }

    private void post() {
        this.board.appendAtHead(Producer.source("requirements-fetcher"),
                List.of(new NewEntry(MemoryId.REQUIREMENTS, "String", STORY)));
    }
}
