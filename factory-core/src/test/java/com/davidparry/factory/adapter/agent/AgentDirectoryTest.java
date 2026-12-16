package com.davidparry.factory.adapter.agent;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.core.io.DefaultResourceLoader;

import com.davidparry.factory.domain.agent.AgentBinding;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.design.ComponentDraft;
import com.davidparry.factory.domain.design.DesignGuard;
import com.davidparry.factory.domain.readiness.CatalogDraft;
import com.davidparry.factory.domain.readiness.ReadinessGuard;
import com.davidparry.factory.domain.readiness.ReadinessVerdict;
import com.davidparry.factory.domain.readiness.RequirementsDocument;

import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.spec.McpSchema.Implementation;
import io.modelcontextprotocol.spec.McpSchema.ListToolsResult;
import io.modelcontextprotocol.spec.McpSchema.Tool;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AgentDirectoryTest {

    private final ClasspathAgentPackLoader packs = new ClasspathAgentPackLoader(new DefaultResourceLoader());

    @Test
    void everyPackOnTheClasspathIsReadWithItsPromptSkillsAndMemory() {
        AgentDirectory.Directory directory = directory(List.of(), List.of());

        assertThat(directory.agents()).extracting(AgentDirectory.AgentView::id)
                .containsExactlyElementsOf(this.packs.load().stream().map(pack -> pack.id().value()).toList());
        assertThat(directory.agents()).filteredOn(agent -> agent.id().equals("readiness")).singleElement()
                .satisfies(readiness -> {
                    assertThat(readiness.modelRole()).as("the judge asks for the decision model")
                            .isEqualTo("decision");
                    assertThat(readiness.systemPrompt()).isNotBlank();
                    assertThat(readiness.skills()).extracting(AgentDirectory.SkillView::id)
                            .containsExactly("ambiguity-default");
                    assertThat(readiness.skills()).allSatisfy(skill -> assertThat(skill.body()).isNotBlank());
                    assertThat(readiness.systemPrompt()).as("a skill is appended to the prompt the model is sent")
                            .contains(readiness.skills().getFirst().body().strip());
                    assertThat(readiness.reads()).extracting(AgentDirectory.ReadView::slice).contains("requirements");
                    assertThat(readiness.reads()).allSatisfy(read -> {
                        assertThat(read.mode()).isLowerCase();
                        assertThat(read.priority()).isLowerCase();
                    });
                    assertThat(readiness.improvement()).isFalse();
                });
        assertThat(directory.agents()).filteredOn(AgentDirectory.AgentView::improvement)
                .extracting(AgentDirectory.AgentView::id)
                .containsExactly("improvement.draft", "improvement.review", "improvement.triage");
    }

    @Test
    void theGuardIsNamedOnlyWhenOneCorrectsTheOutput() {
        AgentDirectory.Directory directory = directory(List.of(
                AgentBinding.of(AgentId.READINESS, RequirementsDocument.class, ReadinessVerdict.class,
                        RequirementsDocument::text, new ReadinessGuard()),
                AgentBinding.of(AgentId.DESIGN_COMPONENTS, RequirementsDocument.class, ComponentDraft.class,
                        RequirementsDocument::text, new DesignGuard()),
                AgentBinding.of(AgentId.REQUIREMENTS_CATALOG, RequirementsDocument.class, CatalogDraft.class,
                        RequirementsDocument::text)), List.of());

        assertThat(guard(directory, "readiness")).isEqualTo("ReadinessGuard");
        assertThat(guard(directory, "design.components")).isEqualTo("DesignGuard");
        assertThat(guard(directory, "requirements.catalog")).as("a pack whose binding takes the output as it comes")
                .isNull();
        assertThat(guard(directory, "traceability")).as("a pack with no binding at all").isNull();
    }

    @Test
    void theToolsOfEveryConnectedServerAreListedAndGivenToTheAgentsAllowedThem() {
        McpSyncClient client = server("client-mcp", "1.2.0", "repositories_for_client");
        McpSyncClient git = server("git-mcp", "0.4.0", "write_file", "clone_repository");

        AgentDirectory.Directory directory = directory(List.of(), List.of(client, git));

        assertThat(directory.servers()).extracting(AgentDirectory.ServerView::name, AgentDirectory.ServerView::version)
                .containsExactly(tuple("client-mcp", "1.2.0"), tuple("git-mcp", "0.4.0"), tuple("factory-cli", ""));
        assertThat(directory.servers().get(1).tools()).as("sorted, so the page does not reorder between reads")
                .containsExactly("clone_repository", "write_file");
        assertThat(directory.servers().getLast().tools()).containsExactly("run_command");
        assertThat(tools(directory, "readiness")).as("the judge checks out a client's projects and can run a command")
                .containsExactly("repositories_for_client", "run_command");
        assertThat(tools(directory, "design.components"))
                .as("the factory clones, and an agent that writes the requirements runs no command").isEmpty();
        assertThat(tools(directory, "requirements.catalog")).isEmpty();
        assertThat(tools(directory, "architecture.survey")).containsExactly("run_command");
        assertThat(tools(directory, "improvement.triage")).as("an improvement agent runs off the graph").isEmpty();
    }

    @Test
    void aServerThatIsNotUpIsLeftOutAndTheDirectoryIsReadOnce() {
        McpSyncClient down = mock(McpSyncClient.class);
        when(down.listTools()).thenThrow(new IllegalStateException("down"));
        McpSyncClient client = server("client-mcp", "1.2.0", "repositories_for_client");
        AgentDirectory directory = new AgentDirectory(this.packs, List.of(), List.of(down, client));

        assertThat(directory.read().servers()).extracting(AgentDirectory.ServerView::name)
                .containsExactly("client-mcp", "factory-cli");
        assertThat(directory.read()).isSameAs(directory.read());
        verify(client, times(1)).listTools();
    }

    @Test
    @SuppressWarnings("unchecked")
    void theSpringListBeanHoldsTheClientsAndANullListIsSkipped() {
        McpSyncClient client = server("client-mcp", "1.2.0", "repositories_for_client");
        ObjectProvider<List<McpSyncClient>> provider = mock(ObjectProvider.class);
        when(provider.orderedStream()).thenAnswer(call -> Stream.of(List.of(client), null));

        AgentDirectory directory = new AgentDirectory(this.packs, List.of(), provider);

        assertThat(directory.read().servers()).extracting(AgentDirectory.ServerView::name)
                .containsExactly("client-mcp", "factory-cli");
    }

    private AgentDirectory.Directory directory(List<AgentBinding<?, ?>> bindings, List<McpSyncClient> clients) {
        return new AgentDirectory(this.packs, bindings, clients).read();
    }

    private static String guard(AgentDirectory.Directory directory, String agent) {
        return view(directory, agent).guard();
    }

    private static List<String> tools(AgentDirectory.Directory directory, String agent) {
        return view(directory, agent).mcpTools();
    }

    private static AgentDirectory.AgentView view(AgentDirectory.Directory directory, String agent) {
        return directory.agents().stream().filter(item -> item.id().equals(agent)).findFirst().orElseThrow();
    }

    private static McpSyncClient server(String name, String version, String... tools) {
        McpSyncClient client = mock(McpSyncClient.class);
        when(client.listTools()).thenReturn(new ListToolsResult(Arrays.stream(tools)
                .map(tool -> Tool.builder(tool).description(tool).inputSchema(Map.of("type", "object")).build())
                .toList(), null));
        when(client.getServerInfo()).thenReturn(new Implementation(name, version));
        return client;
    }
}
