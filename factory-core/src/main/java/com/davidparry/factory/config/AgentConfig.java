package com.davidparry.factory.config;

import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.davidparry.factory.adapter.agent.AgentComposer;
import com.davidparry.factory.adapter.agent.ArchitectureTools;
import com.davidparry.factory.adapter.agent.CheckoutSessions;
import com.davidparry.factory.adapter.agent.BoardTools;
import com.davidparry.factory.adapter.agent.DefaultAgentCatalog;
import com.davidparry.factory.adapter.agent.MemorySearchTools;
import com.davidparry.factory.adapter.agent.NamedTool;
import com.davidparry.factory.domain.agent.AgentBinding;
import com.davidparry.factory.domain.agent.AgentOptions;
import com.davidparry.factory.domain.agent.AgentCatalog;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.ContextSelection;
import com.davidparry.factory.domain.agent.MemorySelectionRequest;
import com.davidparry.factory.domain.delivery.DeliveryBrief;
import com.davidparry.factory.domain.delivery.DeliveryReview;
import com.davidparry.factory.domain.delivery.DevelopmentDraft;
import com.davidparry.factory.domain.assurance.Assessment;
import com.davidparry.factory.domain.assurance.JudgeBrief;
import com.davidparry.factory.domain.assurance.OptionBrief;
import com.davidparry.factory.domain.assurance.OptionScores;
import com.davidparry.factory.domain.assurance.SecurityBrief;
import com.davidparry.factory.domain.assurance.SecurityReport;
import com.davidparry.factory.domain.assurance.SecurityReview;
import com.davidparry.factory.domain.design.ComponentBrief;
import com.davidparry.factory.domain.design.ComponentDraft;
import com.davidparry.factory.domain.design.DesignGuard;
import com.davidparry.factory.domain.design.DesignReview;
import com.davidparry.factory.domain.design.DesignReviewBrief;
import com.davidparry.factory.domain.design.DesignReviewGuard;
import com.davidparry.factory.domain.design.RequirementsAndDraft;
import com.davidparry.factory.domain.design.RiskGuard;
import com.davidparry.factory.domain.design.RiskList;
import com.davidparry.factory.domain.design.TaskPlan;
import com.davidparry.factory.domain.design.TaskPlanBrief;
import com.davidparry.factory.domain.design.TaskPlanGuard;
import com.davidparry.factory.domain.design.TechnicalDesign;
import com.davidparry.factory.domain.design.TechnicalDesignGuard;
import com.davidparry.factory.domain.design.TraceabilityGuard;
import com.davidparry.factory.domain.design.TraceabilityReport;
import com.davidparry.factory.domain.longterm.LongTermMemory;
import com.davidparry.factory.domain.memory.MemoryCodec;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.readiness.ArchitectureBrief;
import com.davidparry.factory.domain.readiness.ArchitectureBriefGuard;
import com.davidparry.factory.domain.readiness.ArchitectureSurvey;
import com.davidparry.factory.domain.readiness.CatalogDraft;
import com.davidparry.factory.domain.readiness.CatalogGuard;
import com.davidparry.factory.domain.readiness.ReadinessGuard;
import com.davidparry.factory.domain.readiness.ReadinessVerdict;
import com.davidparry.factory.domain.readiness.RequirementsDocument;
import com.davidparry.factory.domain.readiness.SessionRepositories;
import com.davidparry.factory.domain.testing.ArchitectureReview;
import com.davidparry.factory.domain.testing.ArchitectureReviewGuard;
import com.davidparry.factory.domain.testing.RedFailureReview;
import com.davidparry.factory.domain.testing.RedTests;
import com.davidparry.factory.domain.testing.RedTestsGuard;
import com.davidparry.factory.domain.testing.ReviewBrief;
import com.davidparry.factory.domain.testing.ScenarioDraft;
import com.davidparry.factory.domain.testing.ScenarioGuard;
import com.davidparry.factory.domain.testing.TestSetupGuard;
import com.davidparry.factory.domain.testing.TestSetupPlan;
import com.davidparry.factory.domain.testing.TestingBrief;

/**
 * The Java side of each agent: its binding of typed input and output and any output guard, the
 * {@link AgentCatalog} that joins every binding to its pack, and the board and memory-search tools
 * a pack can ask for. Policy (model role, prompt, skills, tools, memories) is loaded from the packs
 * under {@code classpath:agents/}.
 */
@Configuration(proxyBeanMethods = false)
public class AgentConfig {

    @Bean
    AgentBinding<ArchitectureSurvey, ArchitectureBrief> architectureSurveyBinding() {
        return AgentBinding.of(AgentId.ARCHITECTURE_SURVEY, ArchitectureSurvey.class, ArchitectureBrief.class,
                ArchitectureSurvey::text, new ArchitectureBriefGuard());
    }

    @Bean
    AgentBinding<RequirementsDocument, ReadinessVerdict> readinessBinding(CheckoutSessions sessions) {
        return AgentBinding.of(AgentId.READINESS, RequirementsDocument.class, ReadinessVerdict.class,
                RequirementsDocument::text, new ReadinessGuard(sessions::projects));
    }

    @Bean
    AgentBinding<RequirementsDocument, CatalogDraft> requirementsCatalogBinding(CheckoutSessions sessions) {
        return AgentBinding.of(AgentId.REQUIREMENTS_CATALOG, RequirementsDocument.class, CatalogDraft.class,
                RequirementsDocument::text, new CatalogGuard(sessions::existing));
    }

    @Bean
    AgentBinding<ComponentBrief, ComponentDraft> designComponentsBinding() {
        return AgentBinding.of(AgentId.DESIGN_COMPONENTS, ComponentBrief.class, ComponentDraft.class,
                ComponentBrief::render, new DesignGuard());
    }

    @Bean
    AgentBinding<RequirementsDocument, RiskList> designRisksBinding(MemoryCodec codec) {
        return AgentBinding.of(AgentId.DESIGN_RISKS, RequirementsDocument.class, RiskList.class,
                RequirementsDocument::text, new RiskGuard(codec));
    }

    @Bean
    AgentBinding<TaskPlanBrief, TaskPlan> designTaskPlanBinding(MemoryCodec codec) {
        return AgentBinding.of(AgentId.DESIGN_TASK_PLAN, TaskPlanBrief.class, TaskPlan.class, TaskPlanBrief::render,
                new TaskPlanGuard(codec));
    }

    @Bean
    AgentBinding<RequirementsAndDraft, TraceabilityReport> traceabilityBinding(MemoryCodec codec) {
        return AgentBinding.of(AgentId.TRACEABILITY, RequirementsAndDraft.class, TraceabilityReport.class,
                RequirementsAndDraft::render, new TraceabilityGuard(codec))
                .with(AgentOptions.computedBy(brief -> TraceabilityReport.of(brief.draft())));
    }

    @Bean
    AgentBinding<DesignReviewBrief, DesignReview> designReviewBinding(MemoryCodec codec) {
        return AgentBinding.of(AgentId.ARCHITECTURE_DESIGN_REVIEW, DesignReviewBrief.class, DesignReview.class,
                DesignReviewBrief::render, new DesignReviewGuard(codec));
    }

    @Bean
    AgentBinding<RequirementsAndDraft, TechnicalDesign> designTechnicalBinding(MemoryCodec codec) {
        return AgentBinding.of(AgentId.DESIGN_TECHNICAL, RequirementsAndDraft.class, TechnicalDesign.class,
                RequirementsAndDraft::render, new TechnicalDesignGuard(codec));
    }

    @Bean
    AgentBinding<TestingBrief, TestSetupPlan> testsSetupBinding() {
        return AgentBinding.of(AgentId.TESTS_SETUP, TestingBrief.class, TestSetupPlan.class, TestingBrief::render,
                new TestSetupGuard());
    }

    @Bean
    AgentBinding<TestingBrief, ScenarioDraft> testsScenariosBinding(SessionRepositories repositories) {
        return AgentBinding.of(AgentId.TESTS_SCENARIOS, TestingBrief.class, ScenarioDraft.class, TestingBrief::render,
                new ScenarioGuard(repositories::written));
    }

    @Bean
    AgentBinding<TestingBrief, RedTests> testsUnitBinding(SessionRepositories repositories) {
        return AgentBinding.of(AgentId.TESTS_UNIT, TestingBrief.class, RedTests.class, TestingBrief::render,
                new RedTestsGuard(repositories::written)).with(AgentOptions.recordedByFactory());
    }

    @Bean
    AgentBinding<RedFailureReview, RedFailureReview.Judgment> redFailureReviewBinding() {
        return AgentBinding.of(AgentId.TESTS_RED_REVIEW, RedFailureReview.class, RedFailureReview.Judgment.class,
                RedFailureReview::render).with(AgentOptions.recordedByFactory());
    }

    @Bean
    AgentBinding<ReviewBrief, ArchitectureReview> architectureReviewBinding(SessionRepositories repositories) {
        return AgentBinding.of(AgentId.ARCHITECTURE_REVIEW, ReviewBrief.class, ArchitectureReview.class,
                ReviewBrief::render, new ArchitectureReviewGuard(repositories)).with(AgentOptions.recordedByFactory());
    }

    @Bean
    AgentBinding<DeliveryBrief, DevelopmentDraft> developmentImplementBinding() {
        return AgentBinding.of(AgentId.DEVELOPMENT_IMPLEMENT, DeliveryBrief.class, DevelopmentDraft.class,
                DeliveryBrief::render).with(AgentOptions.recordedByFactory());
    }

    @Bean
    AgentBinding<DeliveryBrief, DeliveryReview> developmentValidateBinding() {
        return AgentBinding.of(AgentId.DEVELOPMENT_VALIDATE, DeliveryBrief.class, DeliveryReview.class,
                DeliveryBrief::render).with(AgentOptions.checked((brief, review) -> {
                    if (brief.evidence() != null) {
                        com.davidparry.factory.domain.delivery.DeliveryChecks.review(brief, brief.evidence(), review);
                    }
                }));
    }

    @Bean
    AgentBinding<DeliveryBrief, DeliveryReview> architectureDeliveryReviewBinding() {
        return AgentBinding.of(AgentId.ARCHITECTURE_DELIVERY_REVIEW, DeliveryBrief.class, DeliveryReview.class,
                DeliveryBrief::render).with(AgentOptions.recordedByFactory());
    }

    @Bean
    AgentBinding<JudgeBrief, Assessment> qualityJudgeBinding() {
        return AgentBinding.of(AgentId.QUALITY_JUDGE, JudgeBrief.class, Assessment.class, JudgeBrief::render);
    }

    @Bean
    AgentBinding<SecurityBrief, SecurityReview> securityReviewBinding() {
        return AgentBinding.of(AgentId.SECURITY_REVIEW, SecurityBrief.class, SecurityReview.class,
                SecurityBrief::render).with(AgentOptions.checked((brief, review) -> {
                    if (SecurityReport.ALTERNATIVES.equals(brief.checkpoint())) {
                        OptionScores.requireEvery(brief.subject(), review.options());
                    }
                }));
    }

    @Bean
    AgentBinding<OptionBrief, OptionScores> architectureSelectBinding() {
        return AgentBinding.of(AgentId.ARCHITECTURE_SELECT, OptionBrief.class, OptionScores.class,
                OptionBrief::render).with(AgentOptions.checked(
                        (brief, scores) -> OptionScores.requireEvery(brief.text(), scores.scores())));
    }

    @Bean
    AgentBinding<MemorySelectionRequest, ContextSelection> memorySelectorBinding() {
        return AgentBinding.of(AgentId.MEMORY_SELECTOR, MemorySelectionRequest.class, ContextSelection.class,
                MemorySelectionRequest::render);
    }

    /**
     * Joins every binding to its classpath pack; a pack or a binding left without the other fails
     * startup.
     */
    @Bean
    AgentCatalog agentCatalog(List<AgentBinding<?, ?>> bindings, AgentComposer composer) {
        return new DefaultAgentCatalog(composer.compose(bindings));
    }

    /** One stored area of a surveyed repository, for packs that list {@code architecture-area}. */
    @Bean
    NamedTool architectureAreaTool(CheckoutSessions checkouts, MemoryStore memory, MemoryCodec codec) {
        return new NamedTool(ArchitectureTools.ID, new ArchitectureTools(checkouts, memory, codec));
    }

    /** Read-only board access for packs that list the {@code board} tool. */
    @Bean
    NamedTool boardTool(MemoryStore memory) {
        return new NamedTool(BoardTools.ID, new BoardTools(memory));
    }

    /** Long-term memory search for packs that set {@code long-term.search-tool}. */
    @Bean
    NamedTool memorySearchTool(LongTermMemory longTerm) {
        return new NamedTool(MemorySearchTools.ID, new MemorySearchTools(longTerm));
    }
}
