package com.davidparry.factory.adapter.agent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.DefaultResourceLoader;

import com.davidparry.factory.domain.agent.Agent;
import com.davidparry.factory.domain.agent.AgentBinding;
import com.davidparry.factory.domain.agent.AgentOptions;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentPack;
import com.davidparry.factory.domain.agent.AgentSession;
import com.davidparry.factory.domain.agent.AgentSpec;
import com.davidparry.factory.domain.agent.CheckId;
import com.davidparry.factory.domain.agent.CompiledProfile;
import com.davidparry.factory.domain.agent.ContextSelection;
import com.davidparry.factory.domain.agent.MemorySelectionRequest;
import com.davidparry.factory.domain.agent.MemorySelector;
import com.davidparry.factory.domain.agent.ProfileCompiler;
import com.davidparry.factory.domain.agent.ProfileRule;
import com.davidparry.factory.domain.agent.ProfileSource;
import com.davidparry.factory.domain.agent.RuleKind;
import com.davidparry.factory.domain.delivery.DeliveryBrief;
import com.davidparry.factory.domain.delivery.DeliveryReview;
import com.davidparry.factory.domain.delivery.DevelopmentDraft;
import com.davidparry.factory.domain.assurance.Assessment;
import com.davidparry.factory.domain.assurance.JudgeBrief;
import com.davidparry.factory.domain.assurance.OptionBrief;
import com.davidparry.factory.domain.assurance.OptionScores;
import com.davidparry.factory.domain.assurance.SecurityBrief;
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
import com.davidparry.factory.domain.testing.ArchitectureReview;
import com.davidparry.factory.domain.testing.ArchitectureReviewGuard;
import com.davidparry.factory.domain.testing.ProjectSessions;
import com.davidparry.factory.domain.testing.RedFailureReview;
import com.davidparry.factory.domain.testing.RedTests;
import com.davidparry.factory.domain.testing.RedTestsGuard;
import com.davidparry.factory.domain.testing.ReviewBrief;
import com.davidparry.factory.domain.testing.ScenarioDraft;
import com.davidparry.factory.domain.testing.ScenarioGuard;
import com.davidparry.factory.domain.testing.TestSetupGuard;
import com.davidparry.factory.domain.testing.TestSetupPlan;
import com.davidparry.factory.domain.testing.TestingBrief;
import com.davidparry.factory.domain.design.TraceabilityGuard;
import com.davidparry.factory.domain.design.TraceabilityReport;
import com.davidparry.factory.domain.memory.MemoryCodec;
import com.davidparry.factory.domain.readiness.ArchitectureBrief;
import com.davidparry.factory.domain.readiness.ArchitectureBriefGuard;
import com.davidparry.factory.domain.readiness.ArchitectureSurvey;
import com.davidparry.factory.domain.readiness.CatalogDraft;
import com.davidparry.factory.domain.readiness.CatalogGuard;
import com.davidparry.factory.domain.readiness.ReadinessGuard;
import com.davidparry.factory.domain.readiness.ReadinessVerdict;
import com.davidparry.factory.domain.readiness.RequirementsDocument;
import com.davidparry.factory.testsupport.JsonFixtures;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AgentComposerTest {

    private final ClasspathAgentPackLoader packs = new ClasspathAgentPackLoader(new DefaultResourceLoader());

    private final PackAgentFactory factory = mock(PackAgentFactory.class);

    @Test
    void theMemorySelectorIsComposedFirstWithoutASelectorAndThenChoosesForEveryOtherAgent() {
        List<AgentId> created = new ArrayList<>();
        Map<AgentId, MemorySelector> selectors = new HashMap<>();
        when(this.factory.create(any(), any())).thenAnswer(call -> {
            AgentSpec<?, ?> spec = call.getArgument(0);
            created.add(spec.id());
            selectors.put(spec.id(), call.getArgument(1));
            return agent(spec);
        });

        List<Agent<?, ?>> agents = new AgentComposer(this.packs, this.factory).compose(bindings());

        assertThat(created.getFirst()).isEqualTo(AgentId.MEMORY_SELECTOR);
        assertThat(selectors.get(AgentId.MEMORY_SELECTOR)).isNotInstanceOf(AgentMemorySelector.class);
        assertThat(selectors.get(AgentId.READINESS)).isInstanceOf(AgentMemorySelector.class)
                .isSameAs(selectors.get(AgentId.DESIGN_COMPONENTS));
        assertThat(created).noneMatch(AgentId::improvement);
        assertThat(agents).extracting(Agent::id).as("the catalog keeps the workflow packs' order")
                .containsExactlyElementsOf(this.packs.load().stream().map(AgentPack::id)
                        .filter(id -> !id.improvement()).toList());
    }

    @Test
    void aBindingGivenTwiceOrAPackWithoutItsBindingStopsComposition() {
        List<AgentBinding<?, ?>> twice = new ArrayList<>(bindings());
        twice.add(bindings().getFirst());
        List<AgentBinding<?, ?>> missing = bindings().subList(0, bindings().size() - 1);

        assertThatIllegalStateException().isThrownBy(() -> new AgentComposer(this.packs, this.factory).compose(twice))
                .withMessage("Duplicate agent binding for 'readiness'");
        assertThatIllegalStateException().isThrownBy(() -> new AgentComposer(this.packs, this.factory).compose(missing))
                .withMessageStartingWith("Agent packs and Java bindings must match.");
    }

    @Test
    void eachShippedPackRequiresTheCheckOfTheGuardItsBindingCarries() {
        Map<AgentId, List<CheckId>> required = new HashMap<>();
        this.packs.load().forEach(pack -> required.put(pack.id(), pack.requiredChecks()));

        assertThat(bindings()).allSatisfy(binding -> assertThat(required.get(binding.id()))
                .as(binding.id().value()).containsExactlyInAnyOrderElementsOf(binding.guard().checks()));
        assertThat(required.get(AgentId.READINESS)).containsExactly(ReadinessGuard.CHECK);
        assertThat(required.get(AgentId.REQUIREMENTS_CATALOG)).containsExactly(CatalogGuard.CHECK);
        assertThat(required.get(AgentId.MEMORY_SELECTOR)).isEmpty();
    }

    @Test
    void aRequiredCheckThatNothingEnforcesStopsCompositionNamingEveryAgentAndCheck() {
        List<AgentBinding<?, ?>> unguarded = bindings().stream()
                .map(binding -> binding.id().equals(AgentId.READINESS) || binding.id().equals(AgentId.DESIGN_RISKS)
                        ? unguarded(binding) : binding)
                .toList();

        assertThatIllegalStateException()
                .isThrownBy(() -> new AgentComposer(this.packs, this.factory).compose(unguarded))
                .withMessage("Agent packs require checks that nothing enforces: 'design.risks' requires 'risk-guard'; "
                        + "'readiness' requires 'readiness-guard'");
    }

    @Test
    void aCheckTheProfileRequiresMustBeBoundToo() {
        CompiledProfile profile = new ProfileCompiler().compile(new ProfileSource("profiles/factory.yml",
                List.of(new ProfileRule("balanced", RuleKind.REQUIRED_PROCEDURE, "Balance every entry.",
                        List.of(AgentId.TRACEABILITY), List.of(new CheckId("ledger-balance"))))), List.of());
        ClasspathAgentPackLoader profiled = new ClasspathAgentPackLoader(new DefaultResourceLoader(), profile);

        assertThatIllegalStateException()
                .isThrownBy(() -> new AgentComposer(profiled, this.factory).compose(bindings()))
                .withMessage("Agent packs require checks that nothing enforces: 'traceability' requires 'ledger-balance'");
    }

    @SuppressWarnings({ "rawtypes", "unchecked" })
    private static AgentBinding<?, ?> unguarded(AgentBinding binding) {
        return AgentBinding.of(binding.id(), binding.inputType(), binding.outputType(), binding.userMessage());
    }

    private static List<AgentBinding<?, ?>> bindings() {
        MemoryCodec codec = JsonFixtures.codec();
        return List.of(
                AgentBinding.of(AgentId.READINESS, RequirementsDocument.class, ReadinessVerdict.class,
                        RequirementsDocument::text, new ReadinessGuard()),
                AgentBinding.of(AgentId.ARCHITECTURE_SURVEY, ArchitectureSurvey.class, ArchitectureBrief.class,
                        ArchitectureSurvey::text, new ArchitectureBriefGuard()),
                AgentBinding.of(AgentId.REQUIREMENTS_CATALOG, RequirementsDocument.class, CatalogDraft.class,
                        RequirementsDocument::text, new CatalogGuard()),
                AgentBinding.of(AgentId.DESIGN_COMPONENTS, ComponentBrief.class, ComponentDraft.class,
                        ComponentBrief::render, new DesignGuard()),
                AgentBinding.of(AgentId.DESIGN_RISKS, RequirementsDocument.class, RiskList.class,
                        RequirementsDocument::text, new RiskGuard(codec)),
                AgentBinding.of(AgentId.DESIGN_TASK_PLAN, TaskPlanBrief.class, TaskPlan.class,
                        TaskPlanBrief::render, new TaskPlanGuard(codec)),
                AgentBinding.of(AgentId.TRACEABILITY, RequirementsAndDraft.class, TraceabilityReport.class,
                        RequirementsAndDraft::render, new TraceabilityGuard(codec))
                        .with(AgentOptions.computedBy(brief -> TraceabilityReport.of(brief.draft()))),
                AgentBinding.of(AgentId.ARCHITECTURE_DESIGN_REVIEW, DesignReviewBrief.class, DesignReview.class,
                        DesignReviewBrief::render, new DesignReviewGuard(codec)),
                AgentBinding.of(AgentId.DESIGN_TECHNICAL, RequirementsAndDraft.class, TechnicalDesign.class,
                        RequirementsAndDraft::render, new TechnicalDesignGuard(codec)),
                AgentBinding.of(AgentId.TESTS_SETUP, TestingBrief.class, TestSetupPlan.class, TestingBrief::render,
                        new TestSetupGuard()),
                AgentBinding.of(AgentId.TESTS_SCENARIOS, TestingBrief.class, ScenarioDraft.class, TestingBrief::render,
                        new ScenarioGuard(board -> List.of())),
                AgentBinding.of(AgentId.TESTS_UNIT, TestingBrief.class, RedTests.class, TestingBrief::render,
                        new RedTestsGuard(board -> List.of())),
                AgentBinding.of(AgentId.TESTS_RED_REVIEW, RedFailureReview.class, RedFailureReview.Judgment.class,
                        RedFailureReview::render),
                AgentBinding.of(AgentId.ARCHITECTURE_REVIEW, ReviewBrief.class, ArchitectureReview.class,
                        ReviewBrief::render, new ArchitectureReviewGuard(new ProjectSessions() {
                        })),
                AgentBinding.of(AgentId.DEVELOPMENT_IMPLEMENT, DeliveryBrief.class, DevelopmentDraft.class,
                        DeliveryBrief::render),
                AgentBinding.of(AgentId.DEVELOPMENT_VALIDATE, DeliveryBrief.class, DeliveryReview.class,
                        DeliveryBrief::render).with(AgentOptions.checked((brief, review) -> {
                            if (brief.evidence() != null) {
                                com.davidparry.factory.domain.delivery.DeliveryChecks.review(brief, brief.evidence(),
                                        review);
                            }
                        })),
                AgentBinding.of(AgentId.ARCHITECTURE_DELIVERY_REVIEW, DeliveryBrief.class, DeliveryReview.class,
                        DeliveryBrief::render),
                AgentBinding.of(AgentId.QUALITY_JUDGE, JudgeBrief.class, Assessment.class, JudgeBrief::render),
                AgentBinding.of(AgentId.SECURITY_REVIEW, SecurityBrief.class, SecurityReview.class,
                        SecurityBrief::render),
                AgentBinding.of(AgentId.ARCHITECTURE_SELECT, OptionBrief.class, OptionScores.class,
                        OptionBrief::render),
                AgentBinding.of(AgentId.MEMORY_SELECTOR, MemorySelectionRequest.class, ContextSelection.class,
                        MemorySelectionRequest::render));
    }

    private static <I, O> Agent<I, O> agent(AgentSpec<I, O> spec) {
        return new Agent<>() {
            @Override
            public AgentId id() {
                return spec.id();
            }

            @Override
            public Class<I> inputType() {
                return spec.inputType();
            }

            @Override
            public Class<O> outputType() {
                return spec.outputType();
            }

            @Override
            public O run(I input, AgentSession session) {
                throw new UnsupportedOperationException("composition only");
            }
        };
    }
}
