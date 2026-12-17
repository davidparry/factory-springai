package com.davidparry.factory.admin;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import com.davidparry.factory.adapter.memory.InMemoryContextRepository;
import com.davidparry.factory.domain.memory.ContextEntry;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.ContextLocks;
import com.davidparry.factory.domain.memory.ContextRepository;
import com.davidparry.factory.domain.memory.EntryRef;
import com.davidparry.factory.domain.memory.MemoryContext;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.WorkId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Editing, replacing and deleting a memory context through the admin API. */
class ContextAdminControllerTest {

    private static final ContextId BILLING = new ContextId("billing");

    private static final long NOW = Instant.parse("2026-12-16T12:00:00Z").toEpochMilli();

    private final ContextRepository contexts = new InMemoryContextRepository();

    private final List<ContextId> locked = new ArrayList<>();

    private final ContextLocks locks = (context, work) -> {
        this.locked.add(context);
        work.run();
    };

    private final JsonMapper json = JsonMapper.builder().build();

    private final MockMvc mvc = MockMvcBuilders
            .standaloneSetup(new ContextAdminController(this.contexts, this.locks,
                    Clock.fixed(Instant.ofEpochMilli(NOW), ZoneOffset.UTC)))
            .setControllerAdvice(new AdminConfig.MissingPass())
            .setMessageConverters(new JacksonJsonHttpMessageConverter(JsonMapper.builder().build()))
            .addFilters(new AdminTokenFilter(new MockEnvironment()))
            .build();

    /**
     * A correction keeps the entry's place and the board entry it came from, a revocation removes
     * an entry, and an addition follows the rest; each is the person's, and the bindings stay.
     */
    @Test
    void aPersonsEditsAreMadeTogetherAgainstTheVersionTheyRead() throws Exception {
        MemoryContext context = this.contexts.createWithId(BILLING);
        ContextEntry pinned = new ContextEntry(MemoryId.PRIOR_QA, "String", "pinned", "human:human", 1);
        context.bind("note", pinned);
        EntryRef origin = new EntryRef(new WorkId("REQ-0"), 4);
        context.add(new ContextEntry(MemoryId.PRIOR_QA, "String", "Q: currency? A: EUR", "agent:readiness", 1,
                origin));
        context.add(new ContextEntry(MemoryId.PRIOR_QA, "String", "Q: scope? A: invoices", "human:human", 2));
        ContextEntry kept = new ContextEntry(MemoryId.PRIOR_QA, "String", "Q: owner? A: ops", "human:human", 3);
        context.add(kept);
        String version = this.contexts.save(context).version();

        JsonNode edited = body(this.mvc.perform(post("/api/admin/contexts/billing/edits")
                .contentType(MediaType.APPLICATION_JSON).content("""
                        {"version":"%s","edits":[
                          {"kind":"correct","position":0,"payload":"Q: currency? A: USD"},
                          {"kind":"revoke","position":1},
                          {"kind":"add","slice":"prior-qa","type":"String","payload":"Q: retention? A: 90 days"}]}
                        """.formatted(version))).andExpect(status().isOk()));

        MemoryContext stored = this.contexts.findById(BILLING).orElseThrow();
        assertThat(stored.entries()).containsExactly(
                new ContextEntry(MemoryId.PRIOR_QA, "String", "Q: currency? A: USD", "human:human", NOW, origin), kept,
                new ContextEntry(MemoryId.PRIOR_QA, "String", "Q: retention? A: 90 days", "human:human", NOW));
        assertThat(stored.get("note")).contains(pinned);
        assertThat(edited.get("version").asString()).isEqualTo(stored.version()).isNotEqualTo(version);
        assertThat(edited.get("entries")).extracting(entry -> entry.get("origin").isNull() ? null
                : entry.get("origin").asString()).containsExactly("REQ-0#4", null, null);
        assertThat(this.locked).containsExactly(BILLING);
    }

    @Test
    void anEditMadeAgainstAVersionAnotherWriteReplacedIsAConflictAndChangesNothing() throws Exception {
        MemoryContext context = this.contexts.createWithId(BILLING);
        context.add(new ContextEntry(MemoryId.PRIOR_QA, "String", "Q: currency? A: EUR", "human:human", 1));
        String read = this.contexts.save(context).version();
        MemoryContext landed = this.contexts.findById(BILLING).orElseThrow();
        landed.add(new ContextEntry(MemoryId.PRIOR_QA, "String", "Q: scope? A: invoices", "agent:readiness", 2));
        this.contexts.save(landed);

        this.mvc.perform(post("/api/admin/contexts/billing/edits").contentType(MediaType.APPLICATION_JSON)
                .content("{\"version\":\"%s\",\"edits\":[{\"kind\":\"revoke\",\"position\":0}]}".formatted(read)))
                .andExpect(status().isConflict())
                .andExpect(content().string(containsString("Context billing has changed since version %s; read it again"
                        .formatted(read))));
        this.mvc.perform(put("/api/admin/contexts/billing").contentType(MediaType.APPLICATION_JSON)
                .content("{\"version\":\"%s\",\"entries\":[]}".formatted(read))).andExpect(status().isConflict());

        assertThat(this.contexts.findById(BILLING).orElseThrow().entries()).hasSize(2);
    }

    @Test
    void anEditWithoutAVersionOrAnyEditOrWithAnEditItCannotMakeIsRefused() throws Exception {
        MemoryContext context = this.contexts.createWithId(BILLING);
        context.add(new ContextEntry(MemoryId.PRIOR_QA, "String", "Q: currency? A: EUR", "human:human", 1));
        String version = this.contexts.save(context).version();

        refused("{\"edits\":[{\"kind\":\"revoke\",\"position\":0}]}",
                "An edit names the version of the context it was made against");
        refused("{\"version\":\" \",\"edits\":[{\"kind\":\"revoke\",\"position\":0}]}",
                "An edit names the version of the context it was made against");
        refused("{\"version\":\"%s\"}".formatted(version), "An edit request makes at least one edit");
        refused("{\"version\":\"%s\",\"edits\":[]}".formatted(version), "An edit request makes at least one edit");
        refused("{\"version\":\"%s\",\"edits\":[{\"position\":0}]}".formatted(version),
                "An edit's kind is add, correct or revoke, not null");
        refused("{\"version\":\"%s\",\"edits\":[{\"kind\":\"rename\",\"position\":0}]}".formatted(version),
                "An edit's kind is add, correct or revoke, not rename");
        refused("{\"version\":\"%s\",\"edits\":[{\"kind\":\"correct\",\"payload\":\"x\"}]}".formatted(version),
                "A correct edit names the position of its entry");
        refused("{\"version\":\"%s\",\"edits\":[{\"kind\":\"revoke\",\"position\":1}]}".formatted(version),
                "Context billing holds no entry at position 1");
        refused(("{\"version\":\"%s\",\"edits\":[{\"kind\":\"add\",\"slice\":\"prior-qa\",\"type\":\"String\","
                + "\"payload\":\"Q: currency? A: EUR\"}]}").formatted(version),
                "Context billing already holds an entry that says that");

        assertThat(this.contexts.findById(BILLING).orElseThrow().version()).isEqualTo(version);
        this.mvc.perform(post("/api/admin/contexts/missing/edits").contentType(MediaType.APPLICATION_JSON)
                .content("{\"version\":\"%s\",\"edits\":[{\"kind\":\"revoke\",\"position\":0}]}".formatted(version)))
                .andExpect(status().isNotFound());
    }

    @Test
    void replacingEntriesKeepsTheBindingsAndAnEmptyListClearsThem() throws Exception {
        MemoryContext context = this.contexts.createWithId(BILLING);
        ContextEntry kept = new ContextEntry(MemoryId.PRIOR_QA, "String", "pinned", "human:ada", 1);
        context.bind("note", kept);
        context.add(new ContextEntry(MemoryId.PRIOR_QA, "String", "old answer", "human:ada", 1));
        String version = this.contexts.save(context).version();

        this.mvc.perform(put("/api/admin/contexts/billing").contentType(MediaType.APPLICATION_JSON).content("""
                {"version":"%s","entries":[{"slice":"prior-qa","type":"String","payload":"new answer","producer":"human:ada"}]}
                """.formatted(version))).andExpect(status().isOk());

        MemoryContext stored = this.contexts.findById(BILLING).orElseThrow();
        assertThat(stored.entries()).extracting(ContextEntry::payload).containsExactly("new answer");
        assertThat(stored.get("note")).contains(kept);

        this.mvc.perform(put("/api/admin/contexts/billing").contentType(MediaType.APPLICATION_JSON)
                .content("{\"entries\":[]}")).andExpect(status().isOk());
        assertThat(this.contexts.findById(BILLING).orElseThrow().entries()).isEmpty();
        assertThat(this.contexts.findById(BILLING).orElseThrow().get("note")).contains(kept);
        assertThat(this.locked).containsExactly(BILLING, BILLING);
    }

    @Test
    void anEntryARewriteKeepsStillNamesTheBoardEntryItCameFrom() throws Exception {
        MemoryContext context = this.contexts.createWithId(BILLING);
        EntryRef origin = new EntryRef(new WorkId("REQ-1"), 7);
        context.add(new ContextEntry(MemoryId.PRIOR_QA, "String", "Q: currency? A: EUR", "human:ada", 1, origin));
        this.contexts.save(context);

        this.mvc.perform(put("/api/admin/contexts/billing").contentType(MediaType.APPLICATION_JSON).content("""
                {"entries":[{"slice":"prior-qa","type":"String","payload":"Q: currency? A: EUR","producer":"human:ada"},
                            {"slice":"prior-qa","type":"String","payload":"Q: scope? A: invoices","producer":"human:ada"}]}
                """)).andExpect(status().isOk());

        assertThat(this.contexts.findById(BILLING).orElseThrow().entries()).extracting(ContextEntry::origin)
                .containsExactly(origin, null);
    }

    @Test
    void aRewriteWithoutABodyOrWithoutEntriesClearsTheEntries() throws Exception {
        MemoryContext context = this.contexts.createWithId(BILLING);
        context.add(new ContextEntry(MemoryId.PRIOR_QA, "String", "old answer", "human:ada", 1));
        this.contexts.save(context);

        this.mvc.perform(put("/api/admin/contexts/billing")).andExpect(status().isOk());
        assertThat(this.contexts.findById(BILLING).orElseThrow().entries()).isEmpty();

        context = this.contexts.findById(BILLING).orElseThrow();
        context.add(new ContextEntry(MemoryId.PRIOR_QA, "String", "another answer", "human:ada", 2));
        this.contexts.save(context);
        this.mvc.perform(put("/api/admin/contexts/billing").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        assertThat(this.contexts.findById(BILLING).orElseThrow().entries()).isEmpty();
    }

    @Test
    void deletingRemovesTheContextUnderItsLockAndAMissingOneIsLeftAlone() throws Exception {
        this.contexts.save(this.contexts.createWithId(BILLING));

        this.mvc.perform(delete("/api/admin/contexts/billing")).andExpect(status().isNoContent());
        assertThat(this.contexts.findById(BILLING)).isEmpty();
        this.mvc.perform(delete("/api/admin/contexts/billing")).andExpect(status().isNoContent());
        this.mvc.perform(put("/api/admin/contexts/missing").contentType(MediaType.APPLICATION_JSON)
                .content("{\"entries\":[]}")).andExpect(status().isNotFound());
        assertThat(this.locked).containsExactly(BILLING, BILLING, new ContextId("missing"));
    }

    private void refused(String body, String reason) throws Exception {
        this.mvc.perform(post("/api/admin/contexts/billing/edits").contentType(MediaType.APPLICATION_JSON)
                .content(body)).andExpect(status().isBadRequest()).andExpect(content().string(containsString(reason)));
    }

    private JsonNode body(org.springframework.test.web.servlet.ResultActions result) throws Exception {
        return this.json.readTree(result.andReturn().getResponse().getContentAsString());
    }
}
