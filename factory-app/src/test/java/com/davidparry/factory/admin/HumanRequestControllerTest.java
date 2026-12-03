package com.davidparry.factory.admin;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import com.embabel.agent.core.AgentPlatform;

import com.davidparry.factory.adapter.human.HumanLinks;
import com.davidparry.factory.adapter.human.MemoryInbox;
import com.davidparry.factory.adapter.pass.HumanDesk;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.HumanDelivery;
import com.davidparry.factory.domain.run.RequestTokens;
import com.davidparry.factory.testsupport.DesignFailureRules;
import com.davidparry.factory.testsupport.HeldRuns;
import com.davidparry.factory.testsupport.MutableClock;
import com.davidparry.factory.testsupport.ScriptedModels;
import com.davidparry.scripted.ScriptedFactoryTest;

import static com.davidparry.factory.testsupport.HeldRuns.eventually;
import static com.davidparry.factory.testsupport.PassReplies.work;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** The admin work page's view of a run's requests, and a new link for an open one. */
@ScriptedFactoryTest
@TestPropertySource(properties = "factory.hitl.inboxes.team.type=memory")
@Import(DesignFailureRules.class)
class HumanRequestControllerTest {

    @Autowired
    HeldRuns held;

    @Autowired
    HumanDesk desk;

    @Autowired
    HumanLinks links;

    @Autowired
    RequestTokens tokens;

    @Autowired
    AgentPlatform platform;

    @Autowired
    MemoryInbox.Deliveries deliveries;

    @Autowired
    MutableClock clock;

    @Autowired
    ScriptedModels.Scripts scripts;

    private final JsonMapper json = JsonMapper.builder().build();

    @AfterEach
    void forgetTheScripts() {
        this.scripts.reset();
    }

    @Test
    void theWorkPageListsEachRequestWithHowItsNoticesWentButNotItsPage() throws Exception {
        WorkId work = this.held.waiting();
        String token = this.held.token(work);
        String hash = this.tokens.hash(token).orElseThrow();
        this.links.delivered(new WorkId(HumanLinks.context(hash)),
                new HumanDelivery("team", "slack", "opened", "failed", 3, "http-429", this.clock.millis()));

        JsonNode requests = body(mvc("").perform(get("/api/admin/works/" + work.value() + "/human-requests"))
                .andExpect(status().isOk()));

        JsonNode request = requests.get(0);
        assertThat(requests.size()).isEqualTo(1);
        assertThat(request.path("id").asString()).isEqualTo(this.desk.find(token).orElseThrow().request().id());
        assertThat(request.path("status").asString()).isEqualTo("open");
        assertThat(request.path("rule").asString()).isEqualTo("failed");
        assertThat(request.path("reason").asString()).isEqualTo("unauthorized");
        assertThat(request.path("inboxes").toString()).isEqualTo("[\"team\"]");
        assertThat(request.path("outcome").isNull()).isTrue();
        assertThat(request.has("contentHtml")).isFalse();
        JsonNode delivered = request.path("deliveries").get(0);
        assertThat(delivered.path("type").asString()).isEqualTo("memory");
        assertThat(delivered.path("outcome").asString()).isEqualTo("delivered");
        assertThat(delivered.path("attempts").asInt()).isEqualTo(1);
        JsonNode failed = request.path("deliveries").get(1);
        assertThat(failed.path("error").asString()).isEqualTo("http-429");
        assertThat(failed.path("attempts").asInt()).isEqualTo(3);
    }

    @Test
    void aNewLinkReplacesTheOldOneAndIsSentAgain() throws Exception {
        WorkId work = this.held.waiting();
        String old = this.held.token(work);
        String id = this.desk.find(old).orElseThrow().request().id();
        this.deliveries.clear();

        JsonNode link = body(mvc("").perform(post("/api/admin/works/" + work.value() + "/human-requests/" + id
                + "/link")).andExpect(status().isOk()));

        String token = link.path("link").asString().substring(link.path("link").asString().indexOf('#') + 1);
        assertThat(link.path("status").asString()).isEqualTo("open");
        assertThat(this.desk.find(token)).isPresent();
        assertThat(this.desk.find(old)).isEmpty();
        assertThat(eventually(() -> this.deliveries.link(work))).isEqualTo(link.path("link").asString());
    }

    @Test
    void aClosedRequestGetsNoLinkAndAnUnknownOneIsNotFound() throws Exception {
        WorkId work = this.held.waiting();
        String id = this.desk.find(this.held.token(work)).orElseThrow().request().id();
        this.platform.getAgentProcess(work.value()).kill();

        JsonNode link = body(mvc("").perform(post("/api/admin/works/" + work.value() + "/human-requests/" + id
                + "/link")).andExpect(status().isOk()));

        assertThat(link.path("status").asString()).isEqualTo("closed");
        assertThat(link.path("link").isNull()).isTrue();
        mvc("").perform(post("/api/admin/works/" + work.value() + "/human-requests/nope/link"))
                .andExpect(status().isNotFound());
        assertThat(body(mvc("").perform(get("/api/admin/works/" + work().value() + "/human-requests"))).size())
                .isZero();
    }

    @Test
    void theAdminTokenGuardsBoth() throws Exception {
        WorkId work = this.held.waiting();
        String id = this.desk.find(this.held.token(work)).orElseThrow().request().id();
        String requests = "/api/admin/works/" + work.value() + "/human-requests";

        mvc("s3cret").perform(get(requests)).andExpect(status().isUnauthorized());
        mvc("s3cret").perform(post(requests + "/" + id + "/link")).andExpect(status().isUnauthorized());
        mvc("s3cret").perform(get(requests).header("Authorization", "Bearer s3cret")).andExpect(status().isOk());
    }

    private MockMvc mvc(String token) {
        MockEnvironment environment = new MockEnvironment();
        if (!token.isEmpty()) {
            environment.setProperty("factory.admin.token", token);
        }
        return MockMvcBuilders.standaloneSetup(new HumanRequestController(this.desk))
                .setControllerAdvice(new AdminConfig.MissingPass())
                .setMessageConverters(new JacksonJsonHttpMessageConverter(JsonMapper.builder()))
                .addFilters(new AdminTokenFilter(environment))
                .build();
    }

    private JsonNode body(ResultActions actions) throws Exception {
        return this.json.readTree(actions.andReturn().getResponse().getContentAsString());
    }
}
