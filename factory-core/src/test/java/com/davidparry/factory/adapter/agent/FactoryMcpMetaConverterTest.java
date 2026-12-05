package com.davidparry.factory.adapter.agent;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.model.ToolContext;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentObserver;
import com.davidparry.factory.domain.agent.AttemptReport;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.agent.StepFailureException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** What an MCP tool call is allowed to put in {@code params._meta}. */
class FactoryMcpMetaConverterTest {

    private final FactoryMcpMetaConverter converter = new FactoryMcpMetaConverter();

    private final AgentId agent = new AgentId("readiness");

    @Test
    void metaCarriesOnlyTheAgentAndTheCall() {
        Map<String, Object> context = context(this.agent);
        context.put(BoardTools.WORK_KEY, "work-1");
        context.put("requirement", "the customer said this");
        context.put(FactoryMcpMetaConverter.CALL, "call-1");

        Map<String, Object> meta = this.converter.convert(new ToolContext(context));

        assertThat(meta).containsOnlyKeys(FactoryMcpMetaConverter.AGENT, FactoryMcpMetaConverter.CALL)
                .containsEntry(FactoryMcpMetaConverter.AGENT, "readiness")
                .containsEntry(FactoryMcpMetaConverter.CALL, "call-1");
    }

    @Test
    void aMissingCallIdIsMintedAndTheWorkIdStaysOut() {
        Map<String, Object> meta = this.converter.convert(new ToolContext(context(this.agent)));

        assertThat(meta).containsOnlyKeys(FactoryMcpMetaConverter.AGENT, FactoryMcpMetaConverter.CALL);
        assertThat(meta.get(FactoryMcpMetaConverter.AGENT)).isEqualTo("readiness");
        assertThat(meta.get(FactoryMcpMetaConverter.CALL)).isNotNull();
    }

    @Test
    void aMissingAgentFailsBeforeTheCallIsSent() {
        Map<String, Object> context = context(this.agent);
        context.remove(FactoryMcpMetaConverter.AGENT);

        assertThatThrownBy(() -> this.converter.convert(new ToolContext(context)))
                .isInstanceOfSatisfying(StepFailureException.class, this::unverified);
        assertThatThrownBy(() -> this.converter.convert(null)).isInstanceOf(StepFailureException.class);
    }

    @Test
    void anAgentOtherThanTheOneRunningTheStepFails() {
        Map<String, Object> context = context(this.agent);
        context.put(FactoryMcpMetaConverter.AGENT, "design.components");

        assertThatThrownBy(() -> this.converter.convert(new ToolContext(context)))
                .isInstanceOfSatisfying(StepFailureException.class, this::unverified);
    }

    @Test
    void aBlankAgentOrACallWithNoRunningAgentFails() {
        Map<String, Object> blank = context(this.agent);
        blank.put(FactoryMcpMetaConverter.AGENT, " ");
        Map<String, Object> unled = context(this.agent);
        unled.remove(McpCallLedger.KEY);

        assertThatThrownBy(() -> this.converter.convert(new ToolContext(blank)))
                .isInstanceOfSatisfying(StepFailureException.class, this::unverified)
                .hasMessageContaining("MCP tool call has no agent");
        assertThatThrownBy(() -> this.converter.convert(new ToolContext(unled)))
                .isInstanceOfSatisfying(StepFailureException.class, this::unverified)
                .hasMessageContaining("MCP tool call has no running agent");
    }

    private void unverified(StepFailureException ex) {
        assertThat(ex.failure()).isInstanceOf(StepFailure.Fatal.class);
        assertThat(ex.failure().is(ReasonCode.MCP_UNVERIFIED)).isTrue();
    }

    private static Map<String, Object> context(AgentId agent) {
        Map<String, Object> context = new HashMap<>();
        context.put(FactoryMcpMetaConverter.AGENT, agent.value());
        context.put(McpCallLedger.KEY, new McpCallLedger(agent, new AttemptReport(), AgentObserver.none()));
        return context;
    }
}
