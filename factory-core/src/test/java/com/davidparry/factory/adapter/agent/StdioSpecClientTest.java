package com.davidparry.factory.adapter.agent;

import java.nio.file.Path;
import java.time.Duration;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.client.transport.ServerParameters;
import io.modelcontextprotocol.spec.McpSchema.Implementation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class StdioSpecClientTest {

    private static final String JAR = "/opt/factory/factory-spec-mcp.jar";

    @TempDir
    private Path checkout;

    @Test
    void theServerIsTheJarOnThisJvmsJavaWithASmallHeapRootedAtTheCheckout() {
        ServerParameters parameters = new StdioSpecClient(() -> JAR).parameters(this.checkout);

        assertThat(parameters.getCommand())
                .isEqualTo(Path.of(System.getProperty("java.home"), "bin", "java").toString());
        assertThat(parameters.getArgs()).containsExactly("-Xmx64m", "-XX:+UseSerialGC", "-XX:TieredStopAtLevel=1",
                "-jar", JAR);
        assertThat(parameters.getEnv()).containsEntry("SPEC_MCP_ROOT",
                this.checkout.toAbsolutePath().normalize().toString());
    }

    @Test
    void openingGivesTheStartedClient() {
        McpSyncClient started = mock(McpSyncClient.class);
        StdioSpecClient client = new StdioSpecClient("java", () -> JAR, Duration.ofSeconds(2), (parameters, timeout) -> {
            assertThat(timeout).isEqualTo(Duration.ofSeconds(2));
            assertThat(parameters.getCommand()).isEqualTo("java");
            return started;
        });

        assertThat(client.open(this.checkout)).isSameAs(started);
        verify(started).initialize();
    }

    @Test
    void theToolsAreEveryOneTheServerOffers() {
        McpSyncClient started = SpecSessionsTest.server("list_requirements", "include_add");

        assertThat(StdioSpecClient.tools(started)).extracting(tool -> tool.getToolDefinition().name())
                .containsExactly("list_requirements", "include_add");
    }

    @Test
    void aFailedHandshakeNamesTheJarAndTheCheckout() {
        McpSyncClient failed = mock(McpSyncClient.class);
        when(failed.initialize()).thenThrow(new IllegalStateException("down"));
        StdioSpecClient client = new StdioSpecClient("java", () -> JAR, Duration.ofSeconds(2),
                (parameters, timeout) -> failed);

        assertThatThrownBy(() -> client.open(this.checkout)).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("The spec MCP server did not start from " + JAR + " for " + this.checkout + ".");
    }

    @Test
    void theReleaseIsTheNameAndVersionTheServerGaveInItsHandshake() {
        McpSyncClient server = mock(McpSyncClient.class);

        assertThat(StdioSpecClient.release(server)).isEmpty();
        when(server.getServerInfo()).thenReturn(new Implementation("factory-spec-mcp", "0.0.26"));
        assertThat(StdioSpecClient.release(server)).isEqualTo("factory-spec-mcp 0.0.26");
    }
}
