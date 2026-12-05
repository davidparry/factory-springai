package com.davidparry.factory.adapter.agent;

import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.ToolResponseMessage;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.support.ToolCallbacks;
import org.springframework.ai.tool.ToolCallback;

import com.davidparry.factory.adapter.llm.ModelGate;
import com.davidparry.factory.adapter.llm.ModelProvider;
import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.adapter.memory.InMemoryPropositionRepository;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentSession;
import com.davidparry.factory.domain.agent.AgentSpec;
import com.davidparry.factory.domain.agent.ModelRole;
import com.davidparry.factory.domain.longterm.KnowledgeType;
import com.davidparry.factory.domain.longterm.LongTermMemory;
import com.davidparry.factory.domain.longterm.LongTermReference;
import com.davidparry.factory.domain.longterm.LongTermSettings;
import com.davidparry.factory.domain.longterm.Proposition;
import com.davidparry.factory.domain.longterm.PropositionQuery;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.testsupport.JsonFixtures;
import com.davidparry.factory.testsupport.MutableClock;
import com.davidparry.factory.testsupport.OfflineProviders;
import com.davidparry.factory.testsupport.RecordingAgentObserver;
import com.davidparry.factory.testsupport.ScriptedChatModel;
import com.davidparry.factory.testsupport.TestAgents;

import static org.assertj.core.api.Assertions.assertThat;

/** Long-term memory as an agent call sees it: eager propositions in the prompt, the rest by search. */
class PackAgentLongTermTest {

    private static final String VALID = "{\"status\":\"READY\",\"confidence\":0.9}";

    private static final ContextId BILLING = new ContextId("product:billing");

    private static final LongTermReference ANSWERS = new LongTermReference("this product's conventions",
            EnumSet.of(KnowledgeType.PROCEDURAL), 0.5, PropositionQuery.Order.IMPORTANCE, 5, true);

    private final MutableClock clock = new MutableClock(Instant.parse("2026-10-01T00:00:00Z"));

    private final InMemoryMemoryStore memory = new InMemoryMemoryStore(this.clock);

    private final InMemoryPropositionRepository propositions = new InMemoryPropositionRepository();

    private final LongTermMemory longTerm = new LongTermMemory(this.propositions, this.clock,
            LongTermSettings.defaults());

    private final AgentSession session = new AgentSession(new WorkId("REQ-2"));

    @Test
    void eagerPropositionsFromTheRunsContextsAreInThePromptAndMarkedAccessed() {
        Proposition answer = save(KnowledgeType.PROCEDURAL, "Q: currency? A: EUR");
        save(KnowledgeType.EPISODIC, "Requirements REQ-1 were judged READY with confidence 0.90.");
        ScriptedChatModel model = ScriptedChatModel.scripted().respondsWith(VALID).respondsWith(VALID);
        this.clock.advance(Duration.ofMinutes(3));

        agent(model, List.of()).run("are we ready?", this.session.withContexts(List.of(BILLING)));
        String withContext = model.lastPrompt().getUserMessage().getText();
        agent(model, List.of()).run("are we ready?", this.session);
        String without = model.lastPrompt().getUserMessage().getText();

        assertThat(withContext).contains("## Memory: long-term\nQ: currency? A: EUR")
                .as("the reference reads answers only").doesNotContain("judged READY");
        assertThat(without).as("a run without contexts has no long-term memory").doesNotContain("long-term");
        assertThat(this.propositions.findById(answer.id()).orElseThrow().lastAccessed()).isEqualTo(this.clock.instant());
    }

    /**
     * {@link MemorySearchTools} searches only the agent's long-term knowledge types, so a search
     * for retention returns the procedural answer and not the episodic verdict.
     */
    @Test
    void theSearchToolIsScopedToTheRunsContextsAndThePacksTypes() {
        save(KnowledgeType.PROCEDURAL, "Q: retention? A: 90 days");
        save(KnowledgeType.EPISODIC, "Retention was judged READY");
        ScriptedChatModel model = ScriptedChatModel.scripted()
                .respondsWithToolCall("memorySearch", "{\"text\":\"retention\"}")
                .respondsWith(VALID);
        List<ToolCallback> tools = Arrays.asList(ToolCallbacks.from(new MemorySearchTools(this.longTerm)));
        LongTermReference noEager = new LongTermReference(ANSWERS.topic(), ANSWERS.types(), 0.5,
                PropositionQuery.Order.IMPORTANCE, 0, true);

        agent(model, tools, noEager).run("are we ready?", this.session.withContexts(List.of(BILLING)));

        String result = ((ToolResponseMessage) model.lastPrompt().getInstructions().stream()
                .filter(ToolResponseMessage.class::isInstance)
                .findFirst()
                .orElseThrow()).getResponses().getFirst().responseData();
        assertThat(result).contains("Long-term memory on this product's conventions:")
                .contains("(procedural, confidence 1.00): Q: retention? A: 90 days")
                .doesNotContain("judged READY");
    }

    @Test
    void theSearchToolAnswersPlainlyWhenItHasNoScopeOrNoMatch() {
        MemorySearchTools tools = new MemorySearchTools(this.longTerm);
        save(KnowledgeType.PROCEDURAL, "Q: retention? A: 90 days");

        assertThat(tools.memorySearch("retention", new ToolContext(Map.of())))
                .isEqualTo("Long-term memory is not available to this call.");
        assertThat(tools.memorySearch("refunds",
                new ToolContext(MemorySearchTools.context(List.of(BILLING), ANSWERS))))
                .isEqualTo("Nothing in long-term memory on this product's conventions matches 'refunds'.");
        assertThat(tools.memorySearch(" ", new ToolContext(MemorySearchTools.context(List.of(BILLING), ANSWERS))))
                .as("a blank search looks for the topic").startsWith("Nothing in long-term memory");
    }

    @Test
    void theSearchToolNeedsAContextToSearchAndCutsALongSearch() {
        MemorySearchTools tools = new MemorySearchTools(this.longTerm);
        ToolContext scoped = new ToolContext(MemorySearchTools.context(List.of(BILLING), ANSWERS));

        assertThat(tools.memorySearch("retention", null)).isEqualTo("Long-term memory is not available to this call.");
        assertThat(tools.memorySearch("retention", new ToolContext(MemorySearchTools.context(List.of(), ANSWERS))))
                .isEqualTo("Long-term memory is not available to this call.");
        assertThat(tools.memorySearch(null, scoped)).isEqualTo(
                "Nothing in long-term memory on this product's conventions matches 'this product's conventions'.");
        assertThat(tools.memorySearch("r".repeat(MemorySearchTools.TEXT_LIMIT + 50), scoped))
                .endsWith("matches '" + "r".repeat(MemorySearchTools.TEXT_LIMIT) + "'.");
    }

    private Proposition save(KnowledgeType type, String text) {
        return this.propositions.save(Proposition.stated(BILLING, "s:" + text, text, type, 1.0, 0.8, 0, false, null,
                "human:human", this.clock.instant()));
    }

    private PackAgent<String, Verdict> agent(ScriptedChatModel model, List<ToolCallback> tools) {
        return agent(model, tools, ANSWERS);
    }

    private PackAgent<String, Verdict> agent(ScriptedChatModel model, List<ToolCallback> tools,
            LongTermReference reference) {
        AgentSpec.Builder<String, Verdict> spec = AgentSpec.of(new AgentId("probe"), String.class, Verdict.class)
                .modelRole(ModelRole.DECISION)
                .systemPrompt("You are a probe.")
                .userMessage(input -> input)
                .longTerm(reference);
        if (!tools.isEmpty()) {
            spec.tools(MemorySearchTools.ID);
        }
        AgentSpec<String, Verdict> built = spec.build();
        ChatClient.Builder client = ChatClient.builder(model)
                .defaultSystem(built.composedSystemPrompt())
                .defaultAdvisors(new CallGuardAdvisor(OfflineProviders.of(ModelProvider.ANTHROPIC)));
        if (!tools.isEmpty()) {
            client.defaultToolCallbacks(tools);
        }
        return new PackAgent<>(built, TestAgents.unprofiled(client.build()), this.memory, JsonFixtures.codec(),
                JsonFixtures.MAPPER, TestAgents.runtime(new RecordingAgentObserver(), this.longTerm,
                        TestAgents.router(ModelGate.open(), this.clock)));
    }

    record Verdict(String status, double confidence) {
    }
}
