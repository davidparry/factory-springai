package com.davidparry.factory.admin;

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

import com.embabel.agent.spi.ContextRepository;
import com.embabel.dice.proposition.store.InMemoryPropositionRepository;

import com.davidparry.factory.adapter.memory.ContextCodec;
import com.davidparry.factory.adapter.memory.FactoryContext;
import com.davidparry.factory.adapter.memory.InMemoryContexts;
import com.davidparry.factory.adapter.pass.PriorAnswer;
import com.davidparry.factory.domain.memory.Producer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Replacing and deleting a memory context through the admin API. */
class ContextAdminControllerTest {

    private static final String ANSWER = PriorAnswer.class.getName();

    private final ContextRepository contexts = new InMemoryContexts();

    private final JsonMapper json = JsonMapper.builder().build();

    private final MockMvc mvc = MockMvcBuilders
            .standaloneSetup(new ContextAdminController(this.contexts, new ContextCodec(this.json), this.json,
                    new InMemoryPropositionRepository()))
            .setControllerAdvice(new AdminConfig.MissingPass())
            .setMessageConverters(new JacksonJsonHttpMessageConverter(JsonMapper.builder()))
            .addFilters(new AdminTokenFilter(new MockEnvironment()))
            .build();

    @Test
    void replacingTheObjectsReadsEachFromItsTypeAndAnEmptyListClearsThem() throws Exception {
        FactoryContext billing = FactoryContext.empty("billing");
        billing.addObject(PriorAnswer.person("old answer"));
        this.contexts.save(billing);

        JsonNode replaced = body(this.mvc.perform(put("/api/admin/contexts/billing")
                .contentType(MediaType.APPLICATION_JSON).content(rewrite(ANSWER,
                        this.json.writeValueAsString(PriorAnswer.person("new answer")))))
                .andExpect(status().isOk()));

        assertThat(this.contexts.findById("billing").getObjects()).containsExactly(PriorAnswer.person("new answer"));
        JsonNode entry = replaced.path("entries").get(0);
        assertThat(replaced.path("id").asString()).isEqualTo("billing");
        assertThat(entry.path("slice").asString()).isEqualTo("PriorAnswer");
        assertThat(entry.path("type").asString()).isEqualTo(ANSWER);
        assertThat(entry.path("producer").asString()).isEqualTo(Producer.human().toString());
        assertThat(this.json.readValue(entry.path("payload").asString(), PriorAnswer.class))
                .isEqualTo(PriorAnswer.person("new answer"));

        this.mvc.perform(put("/api/admin/contexts/billing").contentType(MediaType.APPLICATION_JSON)
                .content("{\"entries\":[]}")).andExpect(status().isOk());
        this.mvc.perform(put("/api/admin/contexts/billing")).andExpect(status().isOk());
        assertThat(this.contexts.findById("billing")).isNotNull();
        assertThat(this.contexts.findById("billing").getObjects()).isEmpty();
    }

    @Test
    void anEntryOfAnotherTypeOrThatItsTypeCannotReadReplacesNothing() throws Exception {
        FactoryContext billing = FactoryContext.empty("billing");
        billing.addObject(PriorAnswer.person("kept"));
        this.contexts.save(billing);

        this.mvc.perform(put("/api/admin/contexts/billing").contentType(MediaType.APPLICATION_JSON)
                .content(rewrite("java.lang.String", "\"\\\"text\\\"\""))).andExpect(status().isBadRequest());
        this.mvc.perform(put("/api/admin/contexts/billing").contentType(MediaType.APPLICATION_JSON)
                .content(rewrite(ANSWER, "not json"))).andExpect(status().isBadRequest());

        assertThat(this.contexts.findById("billing").getObjects()).containsExactly(PriorAnswer.person("kept"));
    }

    @Test
    void deletingRemovesTheContextAndAMissingOneIsLeftAlone() throws Exception {
        this.contexts.save(FactoryContext.empty("billing"));

        this.mvc.perform(delete("/api/admin/contexts/billing")).andExpect(status().isNoContent());
        assertThat(this.contexts.findById("billing")).isNull();
        this.mvc.perform(delete("/api/admin/contexts/billing")).andExpect(status().isNoContent());
        this.mvc.perform(put("/api/admin/contexts/missing").contentType(MediaType.APPLICATION_JSON)
                .content("{\"entries\":[]}")).andExpect(status().isNotFound());
    }

    private String rewrite(String type, String payload) {
        return this.json.writeValueAsString(new ContextAdminController.Rewrite(List.of(
                new ContextAdminController.Rewrite.Entry("ignored", type, payload, "ignored"))));
    }

    private JsonNode body(ResultActions actions) throws Exception {
        return this.json.readTree(actions.andReturn().getResponse().getContentAsString());
    }
}
