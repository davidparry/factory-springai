package com.davidparry.factory.adapter.assurance;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.spec.McpSchema.CallToolRequest;
import io.modelcontextprotocol.spec.McpSchema.CallToolResult;
import io.modelcontextprotocol.spec.McpSchema.TextContent;

import com.davidparry.factory.adapter.readiness.ApplicationSources;
import com.davidparry.factory.domain.assurance.SecurityEvidence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ConfinedSecurityScannerTest {

    @TempDir
    Path root;

    @Test
    void aConfinedDirectoryIsScannedAndARefusedLocationIsRejected() throws Exception {
        Path tree = this.root.resolve("shop");
        Files.createDirectories(tree);
        ApplicationSources sources = sources();
        McpSyncClient client = mock(McpSyncClient.class);
        when(client.callTool(any(CallToolRequest.class))).thenReturn(new CallToolResult(List.of(new TextContent("""
                {"summary":"Scanned 1 files. Found 0 findings (0 critical, 0 high, 0 medium, 0 info).","findings":[]}
                """)), false, null, Map.of()));
        ConfinedSecurityScanner scanner = new ConfinedSecurityScanner(sources, directory -> client);

        SecurityEvidence evidence = scanner.scan(tree.toString());

        assertThat(evidence.summary()).contains("Scanned 1 files");
        assertThat(evidence.findings()).isEmpty();
        assertThatThrownBy(() -> scanner.scan(this.root.getParent().resolve("outside").toString()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void aServerThatDoesNotStartOrARefusedScanIsANote() throws Exception {
        Path tree = this.root.resolve("shop");
        Files.createDirectories(tree);
        ApplicationSources sources = sources();
        ConfinedSecurityScanner missing = new ConfinedSecurityScanner(sources, directory -> {
            throw new IllegalArgumentException("The spec MCP server did not start.");
        });
        ConfinedSecurityScanner blank = new ConfinedSecurityScanner(sources, directory -> {
            throw new IllegalStateException(" ");
        });
        ConfinedSecurityScanner unnamed = new ConfinedSecurityScanner(sources, directory -> {
            throw new IllegalStateException();
        });
        McpSyncClient refused = mock(McpSyncClient.class);
        when(refused.callTool(any(CallToolRequest.class)))
                .thenReturn(new CallToolResult(List.of(new TextContent("no scan")), true, null, Map.of()));
        doThrow(new IllegalStateException("already gone")).when(refused).close();
        ConfinedSecurityScanner scanner = new ConfinedSecurityScanner(sources, directory -> refused);

        assertThat(missing.scan(tree.toString()).summary()).contains("did not start");
        assertThat(blank.scan(tree.toString()).summary()).contains("IllegalStateException");
        assertThat(unnamed.scan(tree.toString()).summary()).contains("IllegalStateException");
        assertThat(scanner.scan(tree.toString()).summary()).contains("Not scanned:");
    }

    private ApplicationSources sources() {
        return new ApplicationSources(this.root.resolve("cache"), this.root, List.of(), ApplicationSources::resolve,
                Duration.ofSeconds(60), 32);
    }
}
