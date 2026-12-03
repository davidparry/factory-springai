package com.davidparry.factory.config;

import java.time.Clock;
import java.util.List;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.embabel.agent.api.common.Ai;
import com.embabel.common.ai.model.LlmOptions;
import com.embabel.common.ai.model.ModelProvider;
import com.embabel.dice.operations.abstraction.LlmPropositionAbstractor;
import com.embabel.dice.operations.consolidation.AbstractionPass;
import com.embabel.dice.operations.consolidation.ContradictionResolutionPass;
import com.embabel.dice.operations.consolidation.DecaySweepPass;
import com.embabel.dice.projection.memory.CollectorRunner;
import com.embabel.dice.projection.memory.DecayCollectorStrategy;
import com.embabel.dice.projection.memory.DefaultDreamLoopOrchestrator;
import com.embabel.dice.proposition.PropositionRepository;
import com.embabel.dice.proposition.revision.LlmPropositionReviser;
import com.embabel.dice.proposition.store.InMemoryPropositionRepository;

import com.davidparry.factory.adapter.longterm.AnswerProposer;
import com.davidparry.factory.adapter.longterm.DecisionProposer;
import com.davidparry.factory.adapter.longterm.DreamLoop;
import com.davidparry.factory.adapter.longterm.FreshAi;
import com.davidparry.factory.adapter.longterm.LongTermEmbeddings;
import com.davidparry.factory.adapter.longterm.LongTermLearning;
import com.davidparry.factory.adapter.longterm.LongTermStepMemory;
import com.davidparry.factory.adapter.pass.RunLearning;
import com.davidparry.factory.adapter.pass.StepMemory;
import com.davidparry.factory.backend.BackendComponent;
import com.davidparry.factory.backend.ConditionalOnBackend;

/**
 * Long-term memory, as DICE keeps it in the {@code long-term} backend. A completed run's answers and
 * readiness verdict become propositions in each context it ran on, revised by DICE on the
 * {@value LongTermLearning#ROLE} model role against what the context holds, and consolidated by
 * DICE's dream loop: abstraction, contradiction resolution and the decay sweep. A step whose pack
 * has a {@code long-term} block reads them back through a DICE {@code Memory}. Propositions are
 * embedded with Embabel's default embedding model, ONNX all-MiniLM-L6-v2 in this process unless one
 * is configured.
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(LongTermProperties.class)
public class LongTermConfig {

    @Bean
    LongTermEmbeddings longTermEmbeddings(ModelProvider models) {
        return LongTermEmbeddings.of(models);
    }

    /** Propositions in this process, when {@code factory.memory.long-term.backend} is {@code memory}. */
    @Bean
    @ConditionalOnBackend(component = BackendComponent.LONG_TERM, value = "memory")
    PropositionRepository inMemoryPropositions(LongTermEmbeddings embeddings) {
        return new InMemoryPropositionRepository(embeddings.service());
    }

    @Bean
    StepMemory longTermStepMemory(PropositionRepository propositions, LongTermProperties properties) {
        return new LongTermStepMemory(propositions, properties.searchLimit());
    }

    @Bean
    RunLearning longTermLearning(PropositionRepository propositions, ObjectProvider<Ai> ais,
            LongTermProperties properties, Clock clock) {
        Ai ai = new FreshAi(ais::getObject);
        LlmOptions role = LlmOptions.withLlmForRole(LongTermLearning.ROLE);
        LlmPropositionReviser reviser = LlmPropositionReviser.withLlm(role).withAi(ai);
        CollectorRunner decay = CollectorRunner.withRepository(propositions)
                .withStrategy(new DecayCollectorStrategy(properties.staleBelow()))
                .build();
        DreamLoop dreamLoop = new DreamLoop(new DefaultDreamLoopOrchestrator(propositions,
                List.of(new AbstractionPass(LlmPropositionAbstractor.withLlm(role).withAi(ai)),
                        new ContradictionResolutionPass(reviser), new DecaySweepPass(decay, properties.staleBelow())),
                false, properties.consolidateAfter()));
        return new LongTermLearning(propositions,
                List.of(new AnswerProposer(properties.answerImportance()),
                        new DecisionProposer(properties.decisionImportance(), properties.decisionDecay())),
                reviser, dreamLoop, clock);
    }
}
