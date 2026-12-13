package com.davidparry.factory.adapter.agent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.DefaultResourceLoader;

import com.davidparry.factory.domain.agent.Agent;
import com.davidparry.factory.domain.agent.AgentBinding;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentPack;
import com.davidparry.factory.domain.agent.AgentSession;
import com.davidparry.factory.domain.agent.AgentSpec;
import com.davidparry.factory.domain.agent.ContextSelection;
import com.davidparry.factory.domain.agent.MemorySelectionRequest;
import com.davidparry.factory.domain.agent.MemorySelector;
import com.davidparry.factory.domain.design.ComponentDraft;
import com.davidparry.factory.domain.design.RequirementsAndDraft;
import com.davidparry.factory.domain.design.RiskList;
import com.davidparry.factory.domain.design.TaskPlan;
import com.davidparry.factory.domain.design.TechnicalDesign;
import com.davidparry.factory.domain.design.TechnicalDesignGuard;
import com.davidparry.factory.domain.design.TraceabilityReport;
import com.davidparry.factory.domain.readiness.ArchitectureBrief;
import com.davidparry.factory.domain.readiness.ArchitectureSurvey;
import com.davidparry.factory.domain.readiness.CatalogDraft;
import com.davidparry.factory.domain.readiness.ReadinessGuard;
import com.davidparry.factory.domain.readiness.ReadinessVerdict;
import com.davidparry.factory.domain.readiness.RequirementsDocument;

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

    private static List<AgentBinding<?, ?>> bindings() {
        return List.of(
                AgentBinding.of(AgentId.READINESS, RequirementsDocument.class, ReadinessVerdict.class,
                        RequirementsDocument::text, new ReadinessGuard()),
                AgentBinding.of(AgentId.ARCHITECTURE_SURVEY, ArchitectureSurvey.class, ArchitectureBrief.class,
                        ArchitectureSurvey::text),
                AgentBinding.of(AgentId.REQUIREMENTS_CATALOG, RequirementsDocument.class, CatalogDraft.class,
                        RequirementsDocument::text),
                AgentBinding.of(AgentId.DESIGN_COMPONENTS, RequirementsDocument.class, ComponentDraft.class,
                        RequirementsDocument::text),
                AgentBinding.of(AgentId.DESIGN_RISKS, RequirementsDocument.class, RiskList.class,
                        RequirementsDocument::text),
                AgentBinding.of(AgentId.DESIGN_TASK_PLAN, RequirementsAndDraft.class, TaskPlan.class,
                        RequirementsAndDraft::render),
                AgentBinding.of(AgentId.TRACEABILITY, RequirementsAndDraft.class, TraceabilityReport.class,
                        RequirementsAndDraft::render),
                AgentBinding.of(AgentId.DESIGN_TECHNICAL, RequirementsAndDraft.class, TechnicalDesign.class,
                        RequirementsAndDraft::render, new TechnicalDesignGuard(com.davidparry.factory.testsupport.JsonFixtures.codec())),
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
