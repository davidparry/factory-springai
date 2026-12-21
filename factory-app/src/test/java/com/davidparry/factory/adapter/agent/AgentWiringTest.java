package com.davidparry.factory.adapter.agent;

import java.util.List;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.ai.anthropic.AnthropicCacheOptions;
import org.springframework.ai.anthropic.AnthropicCacheStrategy;
import org.springframework.ai.anthropic.AnthropicChatOptions;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.ollama.OllamaChatModel;
import org.springframework.ai.ollama.api.OllamaChatOptions;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import com.davidparry.factory.adapter.llm.GuardedChatClientFactory;
import com.davidparry.factory.adapter.llm.ResolvedModel;
import com.davidparry.factory.domain.agent.Agent;
import com.davidparry.factory.domain.agent.AgentCatalog;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentSession;
import com.davidparry.factory.domain.agent.LlmOptions;
import com.davidparry.factory.domain.agent.ModelRole;
import com.davidparry.factory.domain.design.ComponentBrief;
import com.davidparry.factory.domain.design.ComponentDraft;
import com.davidparry.factory.domain.memory.MemoryEntry;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.model.PromptCache;
import com.davidparry.factory.domain.readiness.CatalogDraft;
import com.davidparry.factory.domain.readiness.ReadinessStatus;
import com.davidparry.factory.domain.readiness.ReadinessVerdict;
import com.davidparry.factory.domain.readiness.RequirementsDocument;
import com.davidparry.factory.observability.AppMeters;
import com.davidparry.factory.testsupport.ScriptedChatModel;
import com.davidparry.factory.testsupport.ScriptedModels;
import com.davidparry.factory.testsupport.Sessions;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Checks that each composed agent really reaches its configured provider with its prompt, skills
 * and options, by reading the prompt the model actually received.
 */
@SpringBootTest
@Import(ScriptedModels.class)
class AgentWiringTest {

    @Autowired
    private AgentCatalog catalog;

    @Autowired
    @Qualifier("anthropicScript")
    private ScriptedChatModel anthropic;

    @Autowired
    @Qualifier("ollamaScript")
    private ScriptedChatModel ollama;

    @Autowired
    private MemoryStore memory;

    @Autowired
    private MeterRegistry meters;

    @Autowired
    private GuardedChatClientFactory models;

    @Autowired
    private OllamaChatModel ollamaModel;

    @Test
    void theReadinessAgentIsTheLocalJudgeWithItsPromptAndSkills() {
        this.ollama.respondsWith(
                "{\"status\":\"READY\",\"confidence\":0.91,\"missing\":[],\"criteriaChecklist\":[\"AC-1\"],\"rationale\":\"cited\"}");

        Agent<RequirementsDocument, ReadinessVerdict> readiness = this.catalog.require(AgentId.READINESS,
                RequirementsDocument.class, ReadinessVerdict.class);
        int anthropicBefore = this.anthropic.callCount();

        AgentSession session = Sessions.fresh();
        ReadinessVerdict verdict = readiness.run(posted(session, "Must do X. AC-1: X happens."), session);

        assertThat(verdict.status()).isEqualTo(ReadinessStatus.READY);
        assertThat(verdict.criteriaChecklist()).containsExactly("AC-1");
        ChatOptions options = this.ollama.lastPrompt().getOptions();
        assertThat(options.getModel()).isEqualTo("qwen3:8b-q4_K_M");
        assertThat(options.getTemperature()).as("a judge must be reproducible").isZero();
        assertThat(this.ollama.lastPrompt().getSystemMessage().getText()).contains("readiness judge")
                .contains("Ambiguity default")
                .contains("NEEDS_CLARIFICATION");
        assertThat(this.anthropic.callCount()).as("design's model is not touched by a readiness call")
                .isEqualTo(anthropicBefore);
    }

    @Test
    void theReadinessGuardDowngradesReadyWithoutACitation() {
        this.ollama.respondsWith(
                "{\"status\":\"READY\",\"confidence\":0.9,\"missing\":[],\"criteriaChecklist\":[],\"rationale\":\"looks fine\"}");

        AgentSession session = Sessions.fresh();
        ReadinessVerdict verdict = this.catalog
                .require(AgentId.READINESS, RequirementsDocument.class, ReadinessVerdict.class)
                .run(posted(session, "Vague stuff without a criterion."), session);

        assertThat(verdict.status()).isEqualTo(ReadinessStatus.NEEDS_CLARIFICATION);
        assertThat(verdict.missing()).contains("cited acceptance criterion");
    }

    @Test
    void twoReadinessRunsOnOneSessionKeepBothDecisionsAndTheSecondWins() {
        this.ollama.respondsWith(
                "{\"status\":\"NEEDS_CLARIFICATION\",\"confidence\":0.4,\"missing\":[\"currency\"],\"criteriaChecklist\":[],\"rationale\":\"first pass\"}")
                .respondsWith(
                        "{\"status\":\"READY\",\"confidence\":0.92,\"missing\":[],\"criteriaChecklist\":[\"AC-1\"],\"rationale\":\"second pass\"}");
        Agent<RequirementsDocument, ReadinessVerdict> readiness = this.catalog.require(AgentId.READINESS,
                RequirementsDocument.class, ReadinessVerdict.class);
        AgentSession session = new AgentSession(new WorkId("wiring-two-runs"));
        double appendedBefore = appendedByReadiness();

        RequirementsDocument requirements = posted(session, "Must charge in EUR. AC-1: the charge is in EUR.");
        readiness.run(requirements, session);
        readiness.run(requirements, session);

        assertThat(this.ollama.lastPrompt().getUserMessage().getText()).as("the second run drew the first decision")
                .contains("## Memory: decisions")
                .contains("first pass");
        assertThat(this.memory.history(session.workId()))
                .filteredOn(entry -> entry.slice().equals(MemoryId.DECISIONS)).hasSize(2)
                .allSatisfy(entry -> {
                    assertThat(entry.slice()).isEqualTo(MemoryId.DECISIONS);
                    assertThat(entry.producer()).isEqualTo(Producer.agent(AgentId.READINESS.value()));
                    assertThat(entry.type()).isEqualTo("ReadinessVerdict");
                });
        assertThat(this.memory.latest(session.workId(), MemoryId.DECISIONS)).map(MemoryEntry::payload)
                .hasValueSatisfying(payload -> assertThat(payload).contains("second pass"));
        assertThat(appendedByReadiness() - appendedBefore).as("every write reaches the metered listener")
                .isEqualTo(2);
    }

    @Test
    void theCatalogReadsThePersonsRequestOnceFromMemoryAheadOfThePictureItIsHanded() {
        this.ollama.respondsWith("{\"criteria\":[{\"id\":\"AC-1\",\"text\":\"Given a pet named Fido is in the catalog, "
                + "when a customer adopts Fido, then the adoption is accepted.\"}],\"overlaps\":[]}");
        AgentSession session = Sessions.fresh();
        RequirementsDocument request = posted(session, "As a customer, I want to adopt a pet, so that the store "
                + "records the adoption.\nGiven a pet named Fido is in the catalog, when a customer adopts Fido, then "
                + "the adoption is accepted.");
        RequirementsDocument picture = new RequirementsDocument("petstore-factory is a Spring Boot service that "
                + "keeps the store's pets in a catalog.");

        CatalogDraft draft = this.catalog.require(AgentId.REQUIREMENTS_CATALOG, RequirementsDocument.class,
                CatalogDraft.class).run(picture, session);

        assertThat(draft.criteria()).hasSize(1);
        assertThat(this.ollama.lastPrompt().getUserMessage().getText())
                .as("shown twice, the request passes for a requirement already in the catalog")
                .startsWith("## Memory: requirements\n" + request.text())
                .containsOnlyOnce(request.text())
                .contains(picture.text());
    }

    @Test
    void theDesignComponentsAgentUsesClaudeWithItsOwnPrompt() {
        this.anthropic.respondsWith(componentJson());

        Agent<ComponentBrief, ComponentDraft> design = this.catalog.require(AgentId.DESIGN_COMPONENTS,
                ComponentBrief.class, ComponentDraft.class);
        int ollamaBefore = this.ollama.callCount();

        ComponentDraft draft = design.run(new ComponentBrief("The billing component charges the card."),
                Sessions.fresh());

        assertThat(draft.names()).containsExactly("Billing");
        ChatOptions options = this.anthropic.lastPrompt().getOptions();
        assertThat(options.getModel()).isEqualTo("claude-sonnet-5-5");
        assertThat(options.getTemperature()).as("Sonnet 5.5 answers 400 to any sampling parameter").isNull();
        assertThat(options.getTopP()).isNull();
        assertThat(options.getTopK()).isNull();
        assertThat(options.getMaxTokens()).as("thinking needs room beyond the answer").isEqualTo(16000);
        assertThat(this.anthropic.lastPrompt().getSystemMessage().getText()).contains("extract the components")
                .contains("Only required components");
        assertThat(this.ollama.callCount()).as("the judge is not touched by a design-components call")
                .isEqualTo(ollamaBefore);
    }

    /**
     * The scripted models take the options type their real provider's model has, so the provider's
     * own fields, such as Anthropic's cache options and Ollama's keep-alive, survive the merge.
     */
    @Test
    void designCachesItsConversationOnClaudeAndTheJudgesModelStaysLoaded() {
        ChatOptions anthropicDefaults = this.anthropic.getOptions();
        ChatOptions ollamaDefaults = this.ollama.getOptions();
        this.anthropic.withOptions(AnthropicChatOptions.builder().build())
                .respondsWith(componentJson());
        this.ollama.withOptions(this.ollamaModel.getOptions()).respondsWith(
                "{\"status\":\"READY\",\"confidence\":0.91,\"missing\":[],\"criteriaChecklist\":[\"AC-1\"],\"rationale\":\"cited\"}");
        try {
            this.catalog.require(AgentId.DESIGN_COMPONENTS, ComponentBrief.class, ComponentDraft.class)
                    .run(new ComponentBrief("The billing component charges the card."), Sessions.fresh());
            this.catalog.require(AgentId.READINESS, RequirementsDocument.class, ReadinessVerdict.class)
                    .run(new RequirementsDocument("Must do X. AC-1: X happens."), Sessions.fresh());
        }
        finally {
            this.anthropic.withOptions(anthropicDefaults);
            this.ollama.withOptions(ollamaDefaults);
        }

        AnthropicCacheOptions cache = ((AnthropicChatOptions) this.anthropic.lastPrompt().getOptions())
                .getCacheOptions();
        assertThat(cache.getStrategy()).as("factory.models.design.prompt-cache")
                .isEqualTo(AnthropicCacheStrategy.CONVERSATION_HISTORY);
        assertThat(cache.isCacheToolResults()).as("its board and memory tools read the rounds before").isTrue();
        ResolvedModel judge = this.models.resolve(ModelRole.DECISION);
        assertThat(judge.promptCache()).as("Ollama caches by itself, so nothing is asked of it")
                .isEqualTo(PromptCache.CONVERSATION);
        assertThat(judge.promptCacheTtl()).isNull();
        assertThat(((OllamaChatOptions) this.ollama.lastPrompt().getOptions()).getKeepAlive())
                .as("spring.ai.ollama.chat.keep-alive").isEqualTo("30m");
    }

    @Test
    void designAgentsFallBackToTheConfiguredLocalModelAndTheJudgeHasNone() {
        assertThat(this.models.candidates(AgentId.DESIGN_COMPONENTS, ModelRole.DESIGN, LlmOptions.none()))
                .extracting(ResolvedModel::model)
                .containsExactly("claude-sonnet-5-5", "qwen3.6:35b-a3b-coding-mtp-q4_K_M");
        assertThat(this.models.candidates(AgentId.READINESS, ModelRole.DECISION, LlmOptions.none()))
                .extracting(ResolvedModel::model).containsExactly("qwen3:8b-q4_K_M");
    }

    /** The catalog step's thinking can use up the judge's reply, so it alone gets more of both. */
    @Test
    void theCatalogRepliesAtLengthOnTheJudgesModelWithTheRoomTheJudgeHasForItsPrompt() {
        ResolvedModel judge = this.models.candidates(AgentId.READINESS, ModelRole.DECISION, LlmOptions.none())
                .getFirst();
        ResolvedModel catalog = this.models.candidates(AgentId.REQUIREMENTS_CATALOG, ModelRole.DECISION,
                LlmOptions.none()).getFirst();

        assertThat(catalog.model()).isEqualTo(judge.model());
        assertThat(judge.maxTokens()).isEqualTo(2048);
        assertThat(catalog.maxTokens()).isEqualTo(4096);
        assertThat(catalog.numCtx()).isEqualTo(20480);
        assertThat(catalog.profile().usable() - catalog.maxTokens()).as("what is left for the catalog's prompt")
                .isEqualTo(judge.profile().usable() - judge.maxTokens());
    }

    @Test
    void whenPriorAnswersOverflowTheJudgesWindowTheSelectorChoosesOnTheDecisionModel() {
        AgentSession session = new AgentSession(new WorkId("wiring-overflow"));
        WorkId work = session.workId();
        for (int i = 1; i <= 40; i++) {
            this.memory.append(work, this.memory.head(work), Producer.human(), List.of(new NewEntry(MemoryId.PRIOR_QA,
                    "String", "Q: question " + i + "? A: " + "answer words ".repeat(300))));
        }
        long newest = this.memory.head(work);
        this.ollama.respondsWith("{\"ids\":[\"e" + newest + "\"],\"confidence\":0.9,\"reason\":\"the latest answer\"}")
                .respondsWith(
                        "{\"status\":\"READY\",\"confidence\":0.9,\"missing\":[],\"criteriaChecklist\":[\"AC-1\"],\"rationale\":\"cited\"}");
        int before = this.ollama.callCount();

        ReadinessVerdict verdict = this.catalog
                .require(AgentId.READINESS, RequirementsDocument.class, ReadinessVerdict.class)
                .run(posted(session, "Must do X. AC-1: X happens."), session);

        assertThat(verdict.status()).isEqualTo(ReadinessStatus.READY);
        assertThat(this.catalog.registered()).contains(AgentId.MEMORY_SELECTOR);
        assertThat(this.ollama.callCount() - before).as("one selection, then the judge").isEqualTo(2);
        Prompt selection = this.ollama.recordedPrompts().get(before);
        Prompt judged = this.ollama.recordedPrompts().get(before + 1);
        assertThat(selection.getSystemMessage().getText()).contains("You choose which memory entries");
        assertThat(selection.getUserMessage().getText()).contains("Agent: readiness")
                .contains("e" + newest + " | prior-qa |")
                .as("the selector sees first lines, not whole entries")
                .doesNotContain("answer words ".repeat(20));
        assertThat(judged.getUserMessage().getText()).contains("Q: question 40?")
                .doesNotContain("Q: question 39?")
                .contains("## Omitted memory");
        assertThat(this.meters.find(AppMeters.CONTEXT_TOKENS)
                .tag("step", AgentId.READINESS.value())
                .tag("outcome", "selected")
                .summary()).isNotNull();
    }

    private double appendedByReadiness() {
        Counter counter = this.meters.find(AppMeters.MEMORY_WRITE)
                .tag("step", AgentId.READINESS.value())
                .tag("outcome", "appended")
                .counter();
        return counter == null ? 0 : counter.count();
    }

    /** The guard reads the board, so the requirements the agent judges are posted there, with a repository. */
    private RequirementsDocument posted(AgentSession session, String text) {
        String requirements = text.contains("https://") ? text
                : text + "\n\nRepository: https://github.com/davidparry/petstore-factory";
        this.memory.append(session.workId(), this.memory.head(session.workId()), Producer.source("requirements-fetcher"),
                List.of(new NewEntry(MemoryId.REQUIREMENTS, "String", requirements)));
        return new RequirementsDocument(requirements);
    }

    private static String componentJson() {
        return "{\"components\":[{\"id\":\"billing\",\"name\":\"Billing\",\"responsibility\":\"charges the card\","
                + "\"requirementIds\":[\"billing\"]}],\"rationale\":\"named in the requirements\"}";
    }
}
