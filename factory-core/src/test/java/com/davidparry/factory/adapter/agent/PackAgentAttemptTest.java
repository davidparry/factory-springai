package com.davidparry.factory.adapter.agent;

import java.time.Clock;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;

import com.davidparry.factory.adapter.llm.ModelGate;
import com.davidparry.factory.adapter.llm.ModelProvider;
import com.davidparry.factory.adapter.llm.ResolvedModel;
import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.adapter.memory.JsonMemoryCodec;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentSession;
import com.davidparry.factory.domain.agent.AgentSpec;
import com.davidparry.factory.domain.agent.AttemptContext;
import com.davidparry.factory.domain.agent.AttemptReport;
import com.davidparry.factory.domain.agent.ManifestPolicy;
import com.davidparry.factory.domain.agent.MemoryPackManifest;
import com.davidparry.factory.domain.agent.ModelRole;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.agent.StepAttempt;
import com.davidparry.factory.domain.agent.StepFailureException;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.memory.MemoryEntry;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.model.ContextBudget;
import com.davidparry.factory.domain.model.ModelProfile;
import com.davidparry.factory.testsupport.JsonFixtures;
import com.davidparry.factory.testsupport.OfflineProviders;
import com.davidparry.factory.testsupport.RecordingAgentObserver;
import com.davidparry.factory.testsupport.ScriptedChatModel;
import com.davidparry.factory.testsupport.TestAgents;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** What an agent call driven by a step runner leaves behind. */
class PackAgentAttemptTest {

    private static final String VALID = "{\"status\":\"READY\",\"confidence\":0.9}";

    private final InMemoryMemoryStore memory = new InMemoryMemoryStore(Clock.systemUTC());

    private final JsonMemoryCodec codec = JsonFixtures.codec();

    private final AgentSession session = new AgentSession(new WorkId("work-1"));

    /**
     * {@link BoardWriter} records a succeeded attempt on the attempts slice right after the output,
     * with its step, tokens, model calls and the output's own payload, then the manifest of the
     * memory pack its call was given, whose digest the record keeps.
     */
    @Test
    void aSucceededAttemptIsRecordedWithItsMemoryPackInTheSameAppendAsTheOutput() {
        ScriptedChatModel model = ScriptedChatModel.scripted().respondsWithUsage(VALID, 900, 50);
        AttemptContext attempt = AttemptContext.first(new StepKey("probe#1"));

        agent(model).run("are we ready?", this.session.withAttempt(attempt));

        List<MemoryEntry> history = this.memory.history(this.session.workId());
        assertThat(history).extracting(MemoryEntry::slice).containsExactly(MemoryId.DECISIONS, MemoryId.ATTEMPTS,
                MemoryId.MEMORY_PACKS);
        assertThat(history).extracting(MemoryEntry::sequence).containsExactly(1L, 2L, 3L);
        StepAttempt record = this.codec.decode(history.get(1), StepAttempt.class);
        assertThat(record.succeeded()).isTrue();
        assertThat(record.step()).isEqualTo("probe#1");
        assertThat(record.tokens()).isEqualTo(950);
        assertThat(record.modelCalls()).isEqualTo(1);
        assertThat(record.output()).isEqualTo(history.get(0).payload());
        MemoryPackManifest manifest = this.codec.decode(history.get(2), MemoryPackManifest.class);
        assertThat(manifest).isEqualTo(attempt.report().pack());
        assertThat(manifest.boardHead()).isZero();
        assertThat(record.packDigest()).isEqualTo(manifest.digest());
        assertThat(record.profileRevision()).isNull();
        assertThat(record.sessionGeneration()).isZero();
    }

    /** Unless manifests are recorded, an attempt is written as attempts always were. */
    @Test
    void withoutManifestsASucceededAttemptNamesNoMemoryPack() {
        AttemptContext attempt = AttemptContext.first(new StepKey("probe#1"));

        agent(ScriptedChatModel.scripted().respondsWith(VALID), ManifestPolicy.none()).run("are we ready?",
                this.session.withAttempt(attempt));

        List<MemoryEntry> history = this.memory.history(this.session.workId());
        assertThat(history).extracting(MemoryEntry::slice).containsExactly(MemoryId.DECISIONS, MemoryId.ATTEMPTS);
        StepAttempt record = this.codec.decode(history.get(1), StepAttempt.class);
        assertThat(record.packDigest()).isNull();
        assertThat(record.profileRevision()).isNull();
        assertThat(record.sessionGeneration()).isNull();
        assertThat(attempt.report().pack()).isNull();
    }

    @Test
    void aCallOutsideAStepWritesNoAttempt() {
        agent(ScriptedChatModel.scripted().respondsWith(VALID)).run("are we ready?", this.session);

        assertThat(this.memory.history(this.session.workId())).extracting(MemoryEntry::slice)
                .containsExactly(MemoryId.DECISIONS);
    }

    @Test
    void theRetryNoteFollowsTheTask() {
        ScriptedChatModel model = ScriptedChatModel.scripted().respondsWith(VALID);
        AttemptContext retry = new AttemptContext(new StepKey("probe#1"), 2,
                "Your previous answer was cut off at the output limit; give the same answer more briefly.", null, null,
                new AttemptReport());

        agent(model).run("are we ready?", this.session.withAttempt(retry));

        assertThat(model.lastPrompt().getUserMessage().getText()).startsWith(
                "are we ready?\n\n## Previous attempt\nYour previous answer was cut off at the output limit; give the same answer more briefly.");
    }

    @Test
    void anAttemptShortOneMatchingMcpCallFailsTheStep() {
        ScriptedChatModel model = ScriptedChatModel.scripted().respondsWith(VALID);
        AttemptContext attempt = AttemptContext.first(new StepKey("probe#1"));
        attempt.report().mcpCall(true);
        attempt.report().mcpCall(false);

        assertThatThrownBy(() -> agent(model).run("are we ready?", this.session.withAttempt(attempt)))
                .isInstanceOfSatisfying(StepFailureException.class, ex -> {
                    assertThat(ex.failure()).isInstanceOf(StepFailure.Fatal.class);
                    assertThat(ex.failure().is(ReasonCode.MCP_UNVERIFIED)).isTrue();
                });

        assertThat(this.memory.history(this.session.workId())).isEmpty();
    }

    @Test
    void aFailedAttemptStillReportsWhatItSpentAndWritesNothing() {
        ScriptedChatModel model = ScriptedChatModel.scripted().respondsWithFinish("{\"status\":\"REA", "max_tokens");
        AttemptContext attempt = AttemptContext.first(new StepKey("probe#1"));

        assertThatThrownBy(() -> agent(model).run("are we ready?", this.session.withAttempt(attempt)))
                .isInstanceOf(StepFailureException.class);

        assertThat(attempt.report().modelCalls()).isEqualTo(1);
        assertThat(attempt.report().fingerprint()).isNotBlank();
        assertThat(attempt.report().pack()).isNotNull();
        assertThat(this.memory.history(this.session.workId())).isEmpty();
    }

    private PackAgent<String, Verdict> agent(ScriptedChatModel model) {
        return agent(model, ManifestPolicy.onAttempt());
    }

    private PackAgent<String, Verdict> agent(ScriptedChatModel model, ManifestPolicy manifests) {
        AgentSpec<String, Verdict> spec = AgentSpec.of(new AgentId("probe"), String.class, Verdict.class)
                .modelRole(ModelRole.DECISION)
                .systemPrompt("You are a probe.")
                .userMessage(input -> input)
                .writeMemories(MemoryId.DECISIONS)
                .build();
        ModelProfile profile = ModelProfile.builder("probe-model").contextWindow(262144).maxOutputTokens(32768).build();
        ResolvedModel resolved = new ResolvedModel(ModelRole.DECISION, ModelProvider.ANTHROPIC, "probe-model", profile,
                1024, 0.0, null);
        ChatClient client = ChatClient.builder(model)
                .defaultSystem(spec.composedSystemPrompt())
                .defaultAdvisors(new CallGuardAdvisor(OfflineProviders.of(ModelProvider.ANTHROPIC)))
                .build();
        return new PackAgent<>(spec, List.of(TestAgents.candidate(resolved, client, ContextBudget.unbounded())),
                this.memory, this.codec, JsonFixtures.MAPPER, TestAgents.runtime(new RecordingAgentObserver(),
                        TestAgents.longTerm(), TestAgents.router(ModelGate.open(), Clock.systemUTC()), manifests));
    }

    record Verdict(String status, double confidence) {
    }
}
