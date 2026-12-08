package com.davidparry.factory.golden;

import java.time.Clock;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;

import com.davidparry.factory.adapter.agent.PackAgent;
import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentSession;
import com.davidparry.factory.domain.agent.AgentSpec;
import com.davidparry.factory.domain.agent.ModelRole;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.readiness.GoldenCase;
import com.davidparry.factory.domain.readiness.ReadinessGuard;
import com.davidparry.factory.domain.readiness.ReadinessVerdict;
import com.davidparry.factory.domain.readiness.RequirementsDocument;
import com.davidparry.factory.testsupport.JsonFixtures;
import com.davidparry.factory.testsupport.ScriptedChatModel;
import com.davidparry.factory.testsupport.TestAgents;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GoldenSetTest {

    @Test
    void anUnknownStatusFailsWhenTheCaseIsLoaded() {
        assertThatThrownBy(() -> GoldenCases.load("golden/broken/unknown-status.json"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("unknown status")
                .hasMessageContaining("SHIPPED");
    }

    @Test
    void eachCasePassesOnTheReadinessAgentWhenTheReplyMeetsIt() {
        for (GoldenCase golden : GoldenCases.readiness()) {
            ReadinessVerdict verdict = judge(golden, reply(golden, golden.requiredCitations()));
            assertThat(golden.satisfiedBy(verdict)).as(golden.name()).isTrue();
        }
    }

    /**
     * {@link GoldenCase#satisfiedBy} needs both the case's status and every acceptance criterion the case
     * requires, so a READY verdict that cites none of them fails the case.
     */
    @Test
    void aReadyReplyThatDropsARequiredCitationFailsTheCase() {
        GoldenCase golden = GoldenCases.readyCited();
        ReadinessVerdict verdict = judge(golden, reply(golden, List.of()));
        assertThat(golden.satisfiedBy(verdict)).isFalse();
    }

    private static ReadinessVerdict judge(GoldenCase golden, String reply) {
        ScriptedChatModel model = ScriptedChatModel.scripted().respondsWith(reply);
        MemoryStore memory = new InMemoryMemoryStore(Clock.systemUTC());
        WorkId work = new WorkId("golden-" + golden.name());
        memory.append(work, memory.head(work), Producer.source("requirements-fetcher"),
                List.of(new NewEntry(MemoryId.REQUIREMENTS, "String", golden.requirements())));
        var spec = AgentSpec.of(AgentId.READINESS, RequirementsDocument.class, ReadinessVerdict.class)
                .modelRole(ModelRole.DECISION)
                .systemPrompt("Judge the requirements.")
                .userMessage(RequirementsDocument::text)
                .guard(new ReadinessGuard())
                .build();
        PackAgent<RequirementsDocument, ReadinessVerdict> agent = new PackAgent<>(spec,
                TestAgents.unprofiled(ChatClient.builder(model).build()), memory, JsonFixtures.codec(),
                JsonFixtures.MAPPER, TestAgents.runtime(com.davidparry.factory.domain.agent.AgentObserver.none()));
        return agent.run(new RequirementsDocument(golden.requirements()), new AgentSession(work));
    }

    private static String reply(GoldenCase golden, List<String> citations) {
        String cited = citations.stream().map(id -> "\"" + id + "\"").reduce((left, right) -> left + "," + right)
                .map(ids -> "[" + ids + "]").orElse("[]");
        String missing = golden.status().name().equals("READY") ? "[]" : "[\"currency\"]";
        return "{\"status\":\"" + golden.status().name() + "\",\"confidence\":0.9,\"missing\":" + missing
                + ",\"criteriaChecklist\":" + cited + ",\"rationale\":\"cited\"}";
    }
}
