package com.davidparry.factory.config;

import java.time.Clock;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import tools.jackson.databind.json.JsonMapper;

import com.davidparry.factory.adapter.events.BoardEventCodec;
import com.davidparry.factory.adapter.memory.InMemoryContextLocks;
import com.davidparry.factory.adapter.memory.InMemoryContextRepository;
import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.adapter.memory.InMemoryPropositionRepository;
import com.davidparry.factory.adapter.memory.JsonMemoryCodec;
import com.davidparry.factory.backend.BackendComponent;
import com.davidparry.factory.backend.ConditionalOnBackend;
import com.davidparry.factory.domain.longterm.AdmissionPolicy;
import com.davidparry.factory.domain.longterm.AnswerProposer;
import com.davidparry.factory.domain.longterm.ConsolidationPass;
import com.davidparry.factory.domain.longterm.Consolidator;
import com.davidparry.factory.domain.longterm.FactAdmissionPolicy;
import com.davidparry.factory.domain.longterm.GateAdmissionPolicy;
import com.davidparry.factory.domain.longterm.LongTermMemory;
import com.davidparry.factory.domain.longterm.LongTermSettings;
import com.davidparry.factory.domain.longterm.MemoryAdmissionService;
import com.davidparry.factory.domain.longterm.PropositionRepository;
import com.davidparry.factory.domain.longterm.Proposer;
import com.davidparry.factory.domain.longterm.TopicViewBuilder;
import com.davidparry.factory.domain.memory.BoardCompactor;
import com.davidparry.factory.domain.memory.Compactor;
import com.davidparry.factory.domain.memory.ContextLocks;
import com.davidparry.factory.domain.memory.ContextRepository;
import com.davidparry.factory.domain.memory.MemoryCodec;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.SessionProjector;
import com.davidparry.factory.domain.model.TokenEstimator;
import com.davidparry.factory.domain.readiness.DecisionProposer;
import com.davidparry.factory.domain.readiness.RequirementsProposer;
import com.davidparry.factory.domain.run.LongTermRunMemory;
import com.davidparry.factory.domain.run.RunMemory;

/**
 * The memory the domain uses, whichever backend holds each part. The in-memory parts are declared
 * here for each part whose backend is {@code memory}, and long-term memory, consolidation and board
 * compaction are built on whichever board store, repositories and locks the selected backends
 * supply.
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(MemoryProperties.class)
public class MemoryConfig {

    /** Projects advisory slices in one write instead of hiding their entries; off unless set. */
    static final String SESSION_PROJECTION = "factory.memory.v2.session-projection.enabled";

    /** Admits by fact key and authority, and builds topic views instead of summaries; off unless set. */
    static final String KNOWLEDGE = "factory.memory.v2.knowledge.enabled";

    /** Leaves readiness verdicts to the episodes that record them; off unless set. */
    static final String RETIRE_VERDICTS = "factory.memory.v2.retire.verdicts";

    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    MemoryCodec memoryCodec(JsonMapper json) {
        return new JsonMemoryCodec(json);
    }

    /** The one event format every {@code factory.memory.events.backends} publisher sends. */
    @Bean
    BoardEventCodec boardEventCodec(JsonMapper json) {
        return new BoardEventCodec(json);
    }

    /**
     * The in-memory adapters, one for each memory part whose backend is {@code memory}; a module
     * declares the part for its own backend. Each part reads its own setting, so neither side
     * depends on which configuration is read first, and {@code BackendConfig} wraps whichever board
     * store is built so listeners hear every write.
     */
    @Bean
    @ConditionalOnBackend(component = BackendComponent.BOARD, value = "memory")
    MemoryStore memoryStore(Clock clock) {
        return new InMemoryMemoryStore(clock);
    }

    @Bean
    @ConditionalOnBackend(component = BackendComponent.CONTEXT, value = "memory")
    ContextRepository contextRepository(MemoryProperties properties) {
        return new InMemoryContextRepository(properties.contextWindowSize());
    }

    @Bean
    @ConditionalOnBackend(component = BackendComponent.LONG_TERM, value = "memory")
    PropositionRepository propositionRepository() {
        return new InMemoryPropositionRepository();
    }

    @Bean
    @ConditionalOnBackend(component = BackendComponent.LOCKS, value = "memory")
    ContextLocks contextLocks() {
        return new InMemoryContextLocks();
    }

    @Bean
    LongTermMemory longTermMemory(PropositionRepository propositions, Clock clock, MemoryProperties properties) {
        return new LongTermMemory(propositions, clock, properties.longTermSettings());
    }

    /**
     * Decides what becomes of each proposal from what its context already holds, by DICE's gates,
     * unless {@code factory.memory.v2.knowledge.enabled} is set.
     */
    @Bean
    @ConditionalOnBooleanProperty(name = KNOWLEDGE, havingValue = false, matchIfMissing = true)
    AdmissionPolicy gateAdmissionPolicy(MemoryProperties properties) {
        return new GateAdmissionPolicy(properties.longTermSettings());
    }

    /** With {@code factory.memory.v2.knowledge.enabled}, a proposal is judged by fact key and authority. */
    @Bean
    @ConditionalOnBooleanProperty(KNOWLEDGE)
    AdmissionPolicy factAdmissionPolicy(MemoryProperties properties) {
        return new FactAdmissionPolicy(properties.longTermSettings());
    }

    /** The one way a proposal is written to long-term memory, under its context's lock. */
    @Bean
    MemoryAdmissionService memoryAdmissionService(PropositionRepository propositions, AdmissionPolicy policy,
            ContextLocks locks) {
        return new MemoryAdmissionService(propositions, policy, locks);
    }

    /** Folds many level-0 statements of one type into one level-1 summary, without a model. */
    @Bean
    @ConditionalOnBooleanProperty(name = KNOWLEDGE, havingValue = false, matchIfMissing = true)
    Consolidator consolidationPass(PropositionRepository propositions, MemoryProperties properties) {
        return new ConsolidationPass(propositions, properties.longTermSettings());
    }

    /**
     * With {@code factory.memory.v2.knowledge.enabled}, each type gets a topic view that names its
     * facts within {@code factory.memory.v2.knowledge.topic-view-tokens}, rewritten only when they change.
     */
    @Bean
    @ConditionalOnBooleanProperty(KNOWLEDGE)
    Consolidator topicViewBuilder(PropositionRepository propositions, TokenEstimator estimator,
            MemoryProperties properties,
            @Value("${factory.memory.v2.knowledge.topic-view-tokens:400}") int topicViewTokens) {
        return new TopicViewBuilder(propositions, properties.longTermSettings(), estimator::estimate, topicViewTokens);
    }

    /**
     * Turns what a completed run learned into propositions in each of its contexts. With
     * {@code factory.memory.v2.retire.verdicts}, readiness verdicts are not among them.
     */
    @Bean
    @Order(RunConfig.LONG_TERM_MEMORY)
    RunMemory longTermRunMemory(PropositionRepository propositions, MemoryAdmissionService admissions,
            Consolidator consolidator, Clock clock, MemoryProperties properties,
            @Value("${factory.requirements.project:Application}") String requirementsProject,
            @Value("${" + RETIRE_VERDICTS + ":false}") boolean retireVerdicts,
            @Value("${" + EpisodeConfig.EPISODES + ":false}") boolean episodes,
            @Value("${" + RunConfig.JOBS + ":false}") boolean jobs) {
        LongTermSettings settings = properties.longTermSettings();
        return new LongTermRunMemory(propositions, proposers(settings, requirementsProject, retireVerdicts, episodes,
                jobs), admissions, consolidator, settings, clock);
    }

    /**
     * Answers, readiness verdicts and accepted requirements, or answers and requirements alone once
     * verdicts are retired. A readiness step's episode records its verdict and how the step ended, so
     * verdicts are retired only while episodes are recorded, which needs their jobs as well.
     */
    static List<Proposer> proposers(LongTermSettings settings, String requirementsProject, boolean retireVerdicts,
            boolean episodes, boolean jobs) {
        if (!retireVerdicts) {
            return List.of(new AnswerProposer(settings), new DecisionProposer(settings),
                    new RequirementsProposer(requirementsProject));
        }
        if (!episodes || !jobs) {
            throw new IllegalStateException(RETIRE_VERDICTS + " needs " + EpisodeConfig.EPISODES + " and "
                    + RunConfig.JOBS + ": a readiness step's episode is what records its verdict instead");
        }
        return List.of(new AnswerProposer(settings), new RequirementsProposer(requirementsProject));
    }

    /** Hides the oldest entries of a slice that outgrew its cap and summarises them, unless projections are on. */
    @Bean
    @ConditionalOnBooleanProperty(name = SESSION_PROJECTION, havingValue = false, matchIfMissing = true)
    Compactor boardCompactor(MemoryStore memory, TokenEstimator estimator, MemoryProperties properties) {
        return new BoardCompactor(memory, estimator, properties.compactSettings());
    }

    /**
     * With {@code factory.memory.v2.session-projection.enabled}, a slice that outgrew its cap is
     * projected in one write instead, and nothing is hidden. Turning it off again brings back the
     * compactor; the projections stay on the board, and prompts read the slice as it is.
     */
    @Bean
    @ConditionalOnBooleanProperty(SESSION_PROJECTION)
    Compactor sessionProjector(MemoryStore memory, MemoryCodec codec, TokenEstimator estimator,
            MemoryProperties properties) {
        return new SessionProjector(memory, codec, estimator, properties.compactSettings());
    }
}
