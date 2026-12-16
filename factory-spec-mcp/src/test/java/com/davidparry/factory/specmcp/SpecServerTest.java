package com.davidparry.factory.specmcp;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import com.davidparry.factory.specmcp.tools.SpecTools;

import io.modelcontextprotocol.spec.McpSchema.Tool;

import static org.assertj.core.api.Assertions.assertThat;

@Timeout(60)
class SpecServerTest {

    @TempDir
    Path dir;

    @Test
    void theHandshakeNamesTheServerItsBuildAndHowToUseTheTools() throws IOException {
        try (PipedSpecServer server = new PipedSpecServer(this.dir.toRealPath())) {
            Map<?, ?> info = (Map<?, ?>) server.handshake().get("serverInfo");
            assertThat(info.get("name")).isEqualTo("factory-spec-mcp");
            assertThat(info.get("version")).isEqualTo(SpecServer.version());
            assertThat(server.handshake()).containsEntry("instructions", SpecServer.INSTRUCTIONS);
        }
        assertThat(SpecServer.version()).matches("\\d+\\.\\d+\\.\\d+(-SNAPSHOT)?");
    }

    @Test
    void theToolsListedAreTheOnesServedEachWithItsSchema() throws IOException {
        try (PipedSpecServer server = new PipedSpecServer(this.dir.toRealPath())) {
            List<Map<String, Object>> tools = server.tools();
            assertThat(tools).extracting(tool -> tool.get("name"))
                .containsExactlyElementsOf(SpecTools.definitions().stream().map(Tool::name).toList());
            assertThat(tools).allSatisfy(tool -> assertThat(((Map<?, ?>) tool.get("inputSchema")).get("type")).isEqualTo("object"));
        }
    }

    @Test
    void aCallThatBreaksItsSchemaIsRefusedBeforeItRunsAndAnUnknownToolIsAProtocolError() throws IOException {
        try (PipedSpecServer server = new PipedSpecServer(this.dir.toRealPath())) {
            PipedSpecServer.Reply reply = server.call("get_requirement", Map.of());
            assertThat(reply.isError()).isTrue();
            assertThat(reply.text()).startsWith("Tool (get_requirement) input validation failed");
            assertThat(server.request("tools/call", Map.of("name", "nope", "arguments", Map.of())))
                .containsEntry("code", -32602);
        }
    }
}
