package com.davidparry.factory.adapter.agent;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.agent.Agent;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentSession;
import com.davidparry.factory.domain.design.ComponentDraft;
import com.davidparry.factory.domain.readiness.ReadinessVerdict;
import com.davidparry.factory.domain.readiness.RequirementsDocument;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

class DefaultAgentCatalogTest {

    @Test
    void returnsTheTypedAgentRegisteredUnderAnId() {
        Agent<RequirementsDocument, ReadinessVerdict> readiness = new StubAgent<>(AgentId.READINESS,
                RequirementsDocument.class, ReadinessVerdict.class);
        DefaultAgentCatalog catalog = new DefaultAgentCatalog(List.<Agent<?, ?>>of(readiness));

        assertThat(catalog.require(AgentId.READINESS, RequirementsDocument.class, ReadinessVerdict.class))
                .isSameAs(readiness);
        assertThat(catalog.registered()).containsExactly(AgentId.READINESS);
    }

    @Test
    void refusesATypeMismatchAndAnUnknownId() {
        Agent<RequirementsDocument, ReadinessVerdict> readiness = new StubAgent<>(AgentId.READINESS,
                RequirementsDocument.class, ReadinessVerdict.class);
        DefaultAgentCatalog catalog = new DefaultAgentCatalog(List.<Agent<?, ?>>of(readiness));

        assertThatIllegalStateException()
                .isThrownBy(() -> catalog.require(AgentId.READINESS, RequirementsDocument.class, ComponentDraft.class))
                .withMessageContaining("ReadinessVerdict")
                .withMessageContaining("ComponentDraft");
        assertThatIllegalStateException()
                .isThrownBy(() -> catalog.require(AgentId.READINESS, String.class, ReadinessVerdict.class))
                .withMessageContaining("not java.lang.String -> ");
        assertThatIllegalStateException()
                .isThrownBy(
                        () -> catalog.require(AgentId.CLARIFICATION, RequirementsDocument.class, ReadinessVerdict.class))
                .withMessageContaining("clarification")
                .withMessageContaining("readiness");
    }

    @Test
    void refusesTwoAgentsWithTheSameId() {
        Agent<RequirementsDocument, ReadinessVerdict> first = new StubAgent<>(AgentId.READINESS,
                RequirementsDocument.class, ReadinessVerdict.class);
        Agent<RequirementsDocument, ReadinessVerdict> second = new StubAgent<>(AgentId.READINESS,
                RequirementsDocument.class, ReadinessVerdict.class);

        assertThatIllegalStateException()
                .isThrownBy(() -> new DefaultAgentCatalog(List.<Agent<?, ?>>of(first, second)))
                .withMessageContaining("readiness");
    }

    private record StubAgent<I, O>(AgentId id, Class<I> inputType, Class<O> outputType) implements Agent<I, O> {

        @Override
        public O run(I input, AgentSession session) {
            throw new UnsupportedOperationException("stubs do not run");
        }
    }
}
