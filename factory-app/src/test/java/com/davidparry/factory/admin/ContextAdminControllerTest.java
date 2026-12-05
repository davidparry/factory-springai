package com.davidparry.factory.admin;

import java.time.Clock;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import tools.jackson.databind.json.JsonMapper;

import com.davidparry.factory.adapter.memory.InMemoryContextRepository;
import com.davidparry.factory.domain.memory.ContextEntry;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.ContextRepository;
import com.davidparry.factory.domain.memory.MemoryContext;
import com.davidparry.factory.domain.memory.MemoryId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Replacing and deleting a memory context through the admin API. */
class ContextAdminControllerTest {

    private final ContextRepository contexts = new InMemoryContextRepository();

    private final MockMvc mvc = MockMvcBuilders
            .standaloneSetup(new ContextAdminController(this.contexts, Clock.systemUTC()))
            .setControllerAdvice(new AdminConfig.MissingPass())
            .setMessageConverters(new JacksonJsonHttpMessageConverter(JsonMapper.builder().build()))
            .addFilters(new AdminTokenFilter(new MockEnvironment()))
            .build();

    @Test
    void replacingEntriesKeepsTheBindingsAndAnEmptyListClearsThem() throws Exception {
        ContextId id = new ContextId("billing");
        MemoryContext context = this.contexts.createWithId(id);
        ContextEntry kept = new ContextEntry(MemoryId.PRIOR_QA, "String", "pinned", "human:ada", 1);
        context.bind("note", kept);
        context.add(new ContextEntry(MemoryId.PRIOR_QA, "String", "old answer", "human:ada", 1));
        this.contexts.save(context);

        this.mvc.perform(put("/api/admin/contexts/billing").contentType(MediaType.APPLICATION_JSON).content("""
                {"entries":[{"slice":"prior-qa","type":"String","payload":"new answer","producer":"human:ada"}]}
                """)).andExpect(status().isOk());

        MemoryContext stored = this.contexts.findById(id).orElseThrow();
        assertThat(stored.entries()).extracting(ContextEntry::payload).containsExactly("new answer");
        assertThat(stored.get("note")).contains(kept);

        this.mvc.perform(put("/api/admin/contexts/billing").contentType(MediaType.APPLICATION_JSON)
                .content("{\"entries\":[]}")).andExpect(status().isOk());
        assertThat(this.contexts.findById(id).orElseThrow().entries()).isEmpty();
        assertThat(this.contexts.findById(id).orElseThrow().get("note")).contains(kept);
    }

    @Test
    void aRewriteWithoutABodyOrWithoutEntriesClearsTheEntries() throws Exception {
        ContextId id = new ContextId("billing");
        MemoryContext context = this.contexts.createWithId(id);
        context.add(new ContextEntry(MemoryId.PRIOR_QA, "String", "old answer", "human:ada", 1));
        this.contexts.save(context);

        this.mvc.perform(put("/api/admin/contexts/billing")).andExpect(status().isOk());
        assertThat(this.contexts.findById(id).orElseThrow().entries()).isEmpty();

        context = this.contexts.findById(id).orElseThrow();
        context.add(new ContextEntry(MemoryId.PRIOR_QA, "String", "another answer", "human:ada", 2));
        this.contexts.save(context);
        this.mvc.perform(put("/api/admin/contexts/billing").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        assertThat(this.contexts.findById(id).orElseThrow().entries()).isEmpty();
    }

    @Test
    void deletingRemovesTheContextAndAMissingOneIsLeftAlone() throws Exception {
        ContextId id = new ContextId("billing");
        this.contexts.save(this.contexts.createWithId(id));

        this.mvc.perform(delete("/api/admin/contexts/billing")).andExpect(status().isNoContent());
        assertThat(this.contexts.findById(id)).isEmpty();
        this.mvc.perform(delete("/api/admin/contexts/billing")).andExpect(status().isNoContent());
        this.mvc.perform(put("/api/admin/contexts/missing").contentType(MediaType.APPLICATION_JSON)
                .content("{\"entries\":[]}")).andExpect(status().isNotFound());
    }
}
