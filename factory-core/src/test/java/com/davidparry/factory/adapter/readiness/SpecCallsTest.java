package com.davidparry.factory.adapter.readiness;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.spec.McpSchema.CallToolRequest;
import io.modelcontextprotocol.spec.McpSchema.CallToolResult;
import io.modelcontextprotocol.spec.McpSchema.Content;
import io.modelcontextprotocol.spec.McpSchema.TextContent;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.testsupport.RecordingAgentObserver;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SpecCallsTest {

    private static final AgentId STEP = AgentId.REQUIREMENTS_CATALOG;

    private static final String STORY = "As a clerk, I want each refund audited, so that the books close.";

    private static final List<String> CRITERIA = List.of("Given a refund, when it is stored, then it is audited");

    private final McpSyncClient client = mock(McpSyncClient.class);

    private final RecordingAgentObserver observer = new RecordingAgentObserver();

    @Test
    void anAskAndARequirementNameAFileAndAParentOnlyWhenTheyAreGiven() {
        answers("{\"id\":\"ASK-001\"}", "{\"id\":\"ASK-002\"}", "{\"id\":\"ASK-003\"}", "{\"id\":\"REQ-001\"}",
                "{\"id\":\"REQ-002\"}", "{\"id\":\"REQ-003\"}", "{}");

        assertThat(SpecCalls.ask(this.client, "Refunds are audited.", "requirements/refunds.json", STEP,
                this.observer)).isEqualTo("ASK-001");
        assertThat(SpecCalls.ask(this.client, "Cards are charged.", " ", STEP, this.observer)).isEqualTo("ASK-002");
        assertThat(SpecCalls.ask(this.client, "Cards are charged.", null, STEP, this.observer)).isEqualTo("ASK-003");
        assertThat(SpecCalls.create(this.client, "ASK-001", "Audit each refund", STORY, CRITERIA,
                "requirements/refunds.json", STEP, this.observer)).isEqualTo("REQ-001");
        assertThat(SpecCalls.create(this.client, " ", "Audit each refund", STORY, CRITERIA, " ", STEP, this.observer))
                .isEqualTo("REQ-002");
        assertThat(SpecCalls.create(this.client, "", "Audit each refund", STORY, CRITERIA, null, STEP, this.observer))
                .isEqualTo("REQ-003");
        assertThat(SpecCalls.ask(this.client, "Nothing is named.", null, STEP, this.observer))
                .as("a reply that names no id").isEmpty();

        Map<String, Object> standing = Map.of("title", "Audit each refund", "story", STORY, "acceptance_criteria",
                CRITERIA);
        assertThat(requests()).extracting(CallToolRequest::name, CallToolRequest::arguments).containsExactly(
                tuple("requirement_create", Map.of("request", "Refunds are audited.", "file",
                        "requirements/refunds.json")),
                tuple("requirement_create", Map.of("request", "Cards are charged.")),
                tuple("requirement_create", Map.of("request", "Cards are charged.")),
                tuple("requirement_create", Map.of("parent", "ASK-001", "title", "Audit each refund", "story", STORY,
                        "acceptance_criteria", CRITERIA, "file", "requirements/refunds.json")),
                tuple("requirement_create", standing), tuple("requirement_create", standing),
                tuple("requirement_create", Map.of("request", "Nothing is named.")));
        assertThat(this.observer.mcpCalls()).hasSize(7).containsOnly("requirements.catalog/requirement_create/traced");
    }

    @Test
    void aFileIsPutInTheCatalogByItsPathInTheCheckout() {
        answers("{\"file\":\"requirements/technical.json\",\"written\":true}");

        SpecCalls.include(this.client, "requirements/technical.json", AgentId.DESIGN_TECHNICAL, this.observer);

        assertThat(requests()).extracting(CallToolRequest::name, CallToolRequest::arguments)
                .containsExactly(tuple("include_add", Map.of("path", "requirements/technical.json")));
        assertThat(this.observer.mcpCalls()).containsExactly("design.technical/include_add/traced");
    }

    @Test
    void anAskGoesWithEverythingUnderItAndProposalsAreSetAsideByNumber() {
        answers("{}", "{}", "{}");

        SpecCalls.delete(this.client, "ASK-001", true, STEP, this.observer);
        SpecCalls.delete(this.client, "REQ-002", false, STEP, this.observer);
        SpecCalls.exclude(this.client, "ASK-001", List.of(2, 3), "the attempt that wrote it failed", STEP,
                this.observer);

        assertThat(requests()).extracting(CallToolRequest::name, CallToolRequest::arguments).containsExactly(
                tuple("requirement_delete", Map.of("id", "ASK-001", "cascade", true)),
                tuple("requirement_delete", Map.of("id", "REQ-002")),
                tuple("requirement_decide", Map.of("id", "ASK-001", "exclude", List.of(
                        Map.of("number", 2, "reason", "the attempt that wrote it failed"),
                        Map.of("number", 3, "reason", "the attempt that wrote it failed")))));
    }

    @Test
    void aValidCatalogHasNoIssueAndAnInvalidOneAlwaysNamesOne() {
        answers("{\"valid\":true}", "{\"valid\":false,\"issues\":[\"REQ-002 has no acceptance criterion\","
                + "\"ASK-001 is not ready\"]}", "{\"valid\":false}");

        assertThat(SpecCalls.validate(this.client, STEP, this.observer)).isEmpty();
        assertThat(SpecCalls.validate(this.client, STEP, this.observer))
                .containsExactly("REQ-002 has no acceptance criterion", "ASK-001 is not ready");
        assertThat(SpecCalls.validate(this.client, STEP, this.observer))
                .containsExactly("validate_spec found the catalog invalid and named no issue");
        assertThat(this.observer.mcpCalls()).hasSize(3).containsOnly("requirements.catalog/validate_spec/traced");
    }

    @Test
    void aPersonsConfirmationIsSentByUserAndTheServersJudgementOfTheAskComesBack() {
        answers("{\"ready\":true}", """
                {"ready":false,"pending":[2,3],
                 "openQuestions":[{"number":1,"text":"Which currency?"},"Who approves a refund?"],
                 "reasons":["proposal 2 is pending","proposal 3 is pending"],"nextStep":"decide proposals 2 and 3"}
                """);

        SpecCalls.Standing ready = SpecCalls.confirm(this.client, "ASK-001", List.of(1, 2), STEP, this.observer);
        SpecCalls.Standing held = SpecCalls.confirm(this.client, "ASK-002", List.of(), STEP, this.observer);

        assertThat(ready).isEqualTo(new SpecCalls.Standing(true, List.of(), List.of(), List.of(), ""));
        assertThat(held).isEqualTo(new SpecCalls.Standing(false, List.of(2, 3),
                List.of("1: Which currency?", "Who approves a refund?"),
                List.of("proposal 2 is pending", "proposal 3 is pending"), "decide proposals 2 and 3"));
        assertThat(requests()).extracting(CallToolRequest::name, CallToolRequest::arguments).containsExactly(
                tuple("requirement_decide", Map.of("id", "ASK-001", "accept", List.of(1, 2), "complete", true,
                        "confirmed", true, "by", "user")),
                tuple("requirement_decide", Map.of("id", "ASK-002", "complete", true, "confirmed", true, "by",
                        "user")));
    }

    @Test
    void aRefusalOrAReplyThatIsNotTheServersJsonIsRefusedInItsOwnWords() {
        when(this.client.callTool(any(CallToolRequest.class))).thenReturn(
                result(true, "parent ASK-009 does not exist"), result(true), result(false, "not json"), result(false),
                result(false, "[1, 2]"));

        assertThatThrownBy(() -> SpecCalls.ask(this.client, "Refunds are audited.", null, STEP, this.observer))
                .isInstanceOf(SpecCalls.Refused.class).hasMessage("parent ASK-009 does not exist");
        assertThatThrownBy(() -> SpecCalls.ask(this.client, "Refunds are audited.", null, STEP, this.observer))
                .isInstanceOf(SpecCalls.Refused.class).hasMessage("The spec server refused requirement_create.");
        assertThatThrownBy(() -> SpecCalls.validate(this.client, STEP, this.observer))
                .isInstanceOf(SpecCalls.Refused.class).hasMessage("The spec server answered validate_spec with not json.");
        assertThatThrownBy(() -> SpecCalls.validate(this.client, STEP, this.observer))
                .isInstanceOf(SpecCalls.Refused.class).hasMessage("The spec server answered validate_spec with nothing.");
        assertThatThrownBy(() -> SpecCalls.validate(this.client, STEP, this.observer))
                .isInstanceOf(SpecCalls.Refused.class).hasMessage("The spec server answered validate_spec with [1, 2].");
        assertThat(this.observer.mcpCalls()).containsExactly("requirements.catalog/requirement_create/failed",
                "requirements.catalog/requirement_create/failed", "requirements.catalog/validate_spec/traced",
                "requirements.catalog/validate_spec/traced", "requirements.catalog/validate_spec/traced");
    }

    private void answers(String... replies) {
        CallToolResult[] results = Arrays.stream(replies).map(reply -> result(false, reply))
                .toArray(CallToolResult[]::new);
        when(this.client.callTool(any(CallToolRequest.class))).thenReturn(results[0],
                Arrays.copyOfRange(results, 1, results.length));
    }

    private List<CallToolRequest> requests() {
        ArgumentCaptor<CallToolRequest> calls = ArgumentCaptor.forClass(CallToolRequest.class);
        verify(this.client, atLeastOnce()).callTool(calls.capture());
        return calls.getAllValues();
    }

    private static CallToolResult result(boolean error, String... texts) {
        List<Content> content = Arrays.stream(texts).map(text -> (Content) new TextContent(text)).toList();
        return new CallToolResult(content, error, null, Map.of());
    }
}
