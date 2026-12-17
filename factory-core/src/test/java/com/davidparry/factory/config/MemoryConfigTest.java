package com.davidparry.factory.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import tools.jackson.databind.json.JsonMapper;

import com.davidparry.factory.domain.longterm.AdmissionPolicy;
import com.davidparry.factory.domain.longterm.AnswerProposer;
import com.davidparry.factory.domain.longterm.ConsolidationPass;
import com.davidparry.factory.domain.longterm.Consolidator;
import com.davidparry.factory.domain.longterm.FactAdmissionPolicy;
import com.davidparry.factory.domain.longterm.GateAdmissionPolicy;
import com.davidparry.factory.domain.longterm.LongTermSettings;
import com.davidparry.factory.domain.longterm.MemoryAdmissionService;
import com.davidparry.factory.domain.longterm.TopicViewBuilder;
import com.davidparry.factory.domain.memory.BoardCompactor;
import com.davidparry.factory.domain.memory.Compactor;
import com.davidparry.factory.domain.memory.SessionProjector;
import com.davidparry.factory.domain.model.TokenEstimator;
import com.davidparry.factory.domain.readiness.DecisionProposer;
import com.davidparry.factory.domain.readiness.RequirementsProposer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

class MemoryConfigTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withUserConfiguration(MemoryConfig.class)
            .withBean(JsonMapper.class, () -> JsonMapper.builder().build())
            .withBean(TokenEstimator.class, () -> String::length);

    @Test
    void theCompactorHidesEntriesUnlessSessionProjectionIsOn() {
        this.runner.run(context -> assertThat(context.getBean(Compactor.class)).isInstanceOf(BoardCompactor.class));
        this.runner.withPropertyValues(MemoryConfig.SESSION_PROJECTION + "=false")
                .run(context -> assertThat(context.getBean(Compactor.class)).isInstanceOf(BoardCompactor.class));
    }

    /** Verdicts become propositions until they are retired, which only recorded episodes may do. */
    @Test
    void readinessVerdictsBecomePropositionsUntilRetiredWhileEpisodesRecordThem() {
        LongTermSettings settings = LongTermSettings.defaults();

        assertThat(MemoryConfig.proposers(settings, "Billing", false, false, false))
                .hasExactlyElementsOfTypes(AnswerProposer.class, DecisionProposer.class, RequirementsProposer.class);
        assertThat(MemoryConfig.proposers(settings, "Billing", true, true, true))
                .hasExactlyElementsOfTypes(AnswerProposer.class, RequirementsProposer.class);
        for (boolean[] recorded : new boolean[][] { { false, true }, { true, false } }) {
            assertThatIllegalStateException()
                    .isThrownBy(() -> MemoryConfig.proposers(settings, "Billing", true, recorded[0], recorded[1]))
                    .withMessage("factory.memory.v2.retire.verdicts needs factory.memory.v2.episodes.enabled and "
                            + "factory.memory.v2.jobs.enabled: a readiness step's episode is what records its verdict "
                            + "instead");
        }
    }

    @Test
    void withSessionProjectionOnTheProjectorIsTheOnlyCompactor() {
        this.runner.withPropertyValues(MemoryConfig.SESSION_PROJECTION + "=true")
                .run(context -> assertThat(context.getBeansOfType(Compactor.class).values()).singleElement()
                        .isInstanceOf(SessionProjector.class));
    }

    @Test
    void theGatesAndTheConsolidationPassDecideUnlessKnowledgeIsOn() {
        this.runner.run(context -> {
            assertThat(context.getBean(AdmissionPolicy.class)).isInstanceOf(GateAdmissionPolicy.class);
            assertThat(context.getBean(Consolidator.class)).isInstanceOf(ConsolidationPass.class);
            assertThat(context).hasSingleBean(MemoryAdmissionService.class).hasBean("longTermRunMemory");
        });
        this.runner.withPropertyValues(MemoryConfig.KNOWLEDGE + "=false")
                .run(context -> assertThat(context.getBean(AdmissionPolicy.class)).isInstanceOf(GateAdmissionPolicy.class));
    }

    @Test
    void withKnowledgeOnFactKeysAndAuthorityDecideAndTopicViewsReplaceSummaries() {
        this.runner.withPropertyValues(MemoryConfig.KNOWLEDGE + "=true",
                "factory.memory.v2.knowledge.topic-view-tokens=50").run(context -> {
                    assertThat(context.getBeansOfType(AdmissionPolicy.class).values()).singleElement()
                            .isInstanceOf(FactAdmissionPolicy.class);
                    assertThat(context.getBeansOfType(Consolidator.class).values()).singleElement()
                            .isInstanceOf(TopicViewBuilder.class);
                });
    }
}
