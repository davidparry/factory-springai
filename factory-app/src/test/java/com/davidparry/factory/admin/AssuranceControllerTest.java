package com.davidparry.factory.admin;

import java.time.Clock;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import com.davidparry.factory.adapter.assurance.Assurance;
import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AttemptContext;
import com.davidparry.factory.domain.agent.AttemptReport;
import com.davidparry.factory.domain.agent.StepAttempt;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.assurance.SecurityFinding;
import com.davidparry.factory.domain.assurance.SecurityReport;
import com.davidparry.factory.domain.assurance.SecurityReview;
import com.davidparry.factory.domain.assurance.Severity;
import com.davidparry.factory.domain.improvement.Finding;
import com.davidparry.factory.domain.improvement.FindingStore;
import com.davidparry.factory.domain.memory.MemoryCodec;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.testsupport.JsonFixtures;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** A run's security rating, the findings kept across runs, and a review of one repository. */
class AssuranceControllerTest {

    private final JsonMapper json = JsonMapper.builder().build();

    private final MemoryStore memory = new InMemoryMemoryStore(Clock.systemUTC());

    private final MemoryCodec codec = JsonFixtures.codec();

    private final FindingStore findings = new FindingStore(this.memory, this.codec);

    private final WorkId work = new WorkId("REQ-7");

    private final Assurance assurance = new Assurance(null, null, null, null, null, null, "") {
        @Override
        public SecurityReport standalone(String repository) {
            return SecurityReport.of(SecurityReport.STANDALONE,
                    new SecurityReview("reviewed " + repository, 0.8, List.of(), List.of(), List.of()));
        }
    };

    private final MockMvc mvc = MockMvcBuilders
            .standaloneSetup(new AssuranceController(this.assurance, this.findings, this.memory, this.codec))
            .setMessageConverters(new JacksonJsonHttpMessageConverter(JsonMapper.builder().build()))
            .addFilters(new AdminTokenFilter(new MockEnvironment()))
            .build();

    @Test
    void aRunWithNoSecurityCheckpointIsUnrated() throws Exception {
        JsonNode rating = body(this.mvc.perform(get("/api/admin/runs/REQ-7/security")).andExpect(status().isOk()));

        assertThat(rating.get("score").asInt()).isEqualTo(100);
        assertThat(rating.get("grade").asString()).isEqualTo("A");
        assertThat(rating.get("confidence").asDouble()).isEqualTo(0.0);
        assertThat(rating.get("blocked").asBoolean()).isFalse();
        assertThat(rating.get("checkpoints").asInt()).isEqualTo(0);
    }

    @Test
    void theRatingComesFromTheLastSuccessfulSecurityReview() throws Exception {
        record(AgentId.READINESS, succeeded(AgentId.READINESS, 1, "ready"));
        record(AgentId.SECURITY_REVIEW, failed(1));
        record(AgentId.SECURITY_REVIEW, succeeded(AgentId.SECURITY_REVIEW, 2, report(SecurityReport.BASELINE,
                new SecurityFinding("auth", "high", "open admin", "no token", "require one", ""))));
        record(AgentId.SECURITY_REVIEW, succeeded(AgentId.SECURITY_REVIEW, 3, report(SecurityReport.DESIGN,
                new SecurityFinding("secrets", "critical", "logged key", "the key is in the log", "drop it", ""))));

        JsonNode rating = body(this.mvc.perform(get("/api/admin/runs/REQ-7/security")).andExpect(status().isOk()));

        assertThat(rating.get("score").asInt()).isEqualTo(39);
        assertThat(rating.get("grade").asString()).isEqualTo("F");
        assertThat(rating.get("confidence").asDouble()).isEqualTo(0.7);
        assertThat(rating.get("blocked").asBoolean()).isTrue();
        assertThat(rating.get("checkpoints").asInt()).isEqualTo(2);
    }

    @Test
    void aReviewTheAgentRecordedStillRatesTheRun() throws Exception {
        record(AgentId.SECURITY_REVIEW, succeeded(AgentId.SECURITY_REVIEW, 1,
                new SecurityReview("assessed", 0.7, List.of(new SecurityFinding("auth", "high", "open admin",
                        "no token", "require one", "")), List.of(), List.of())));

        JsonNode rating = body(this.mvc.perform(get("/api/admin/runs/REQ-7/security")).andExpect(status().isOk()));

        assertThat(rating.get("score").asInt()).isEqualTo(80);
        assertThat(rating.get("checkpoints").asInt()).isEqualTo(1);
    }

    @Test
    void findingsAreReturnedMostUrgentFirst() throws Exception {
        Finding later = Finding.open(Finding.Category.APPLICATION, "shop", "auth", "token missing", "judge", "REQ-7",
                "seen", Severity.LOW, "anyone can call", "require a token", "a token is required");
        Finding sooner = Finding.open(Finding.Category.FRAMEWORK, Finding.FACTORY, "sandbox", "host build", "review",
                "REQ-8", "seen", Severity.HIGH, "the host runs the build", "use the container", "the build is sandboxed");
        this.findings.report(later);
        this.findings.report(sooner);

        JsonNode listed = body(this.mvc.perform(get("/api/admin/findings")).andExpect(status().isOk()));

        assertThat(listed).extracting(node -> node.get("title").asString()).containsExactly("host build", "token missing");
        assertThat(listed.get(0).get("priority").asInt()).isLessThan(listed.get(1).get("priority").asInt());
    }

    @Test
    void aStandaloneReviewReturnsTheReportForThatRepository() throws Exception {
        JsonNode report = body(this.mvc.perform(post("/api/admin/security/review")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"repository\":\"https://github.com/acme/shop\"}")).andExpect(status().isOk()));

        assertThat(report.get("checkpoint").asString()).isEqualTo(SecurityReport.STANDALONE);
        assertThat(report.get("review").get("summary").asString()).isEqualTo("reviewed https://github.com/acme/shop");
        assertThat(report.get("rating").get("score").asInt()).isEqualTo(100);
    }

    private void record(AgentId agent, StepAttempt attempt) {
        this.memory.append(this.work, this.memory.head(this.work), Producer.agent(agent.value()),
                List.of(this.codec.entry(MemoryId.ATTEMPTS, attempt)));
    }

    private StepAttempt succeeded(AgentId agent, int number, Object output) {
        return StepAttempt.succeeded(new AttemptContext(StepKey.of(agent, number), number, null, null, null,
                new AttemptReport()), agent, this.codec.typeOf(output.getClass()), this.codec.encode(output));
    }

    private StepAttempt failed(int number) {
        return StepAttempt.failed(new AttemptContext(StepKey.of(AgentId.SECURITY_REVIEW, number), number, null, null,
                null, new AttemptReport()), AgentId.SECURITY_REVIEW,
                new StepFailure.Semantic("schema-invalid", "no summary"));
    }

    private static SecurityReport report(String checkpoint, SecurityFinding finding) {
        return SecurityReport.of(checkpoint, new SecurityReview("assessed", 0.7, List.of(finding), List.of(), List.of()));
    }

    private JsonNode body(ResultActions result) throws Exception {
        return this.json.readTree(result.andReturn().getResponse().getContentAsString());
    }
}
