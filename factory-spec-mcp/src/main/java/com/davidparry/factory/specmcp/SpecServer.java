package com.davidparry.factory.specmcp;

import java.nio.file.Path;
import java.util.ResourceBundle;

import com.davidparry.factory.specmcp.project.RunSettings;
import com.davidparry.factory.specmcp.tools.SpecTools;

import io.modelcontextprotocol.server.McpServer;
import io.modelcontextprotocol.server.McpSyncServer;
import io.modelcontextprotocol.spec.McpSchema.ServerCapabilities;
import io.modelcontextprotocol.spec.McpServerTransportProvider;

/**
 * The spec MCP server: the {@link SpecTools} of one project root behind an MCP transport. It names itself
 * {@value #NAME} with the version it was built as, which the factory records with every catalog write so a
 * spec change can be traced to the server that made it.
 */
public final class SpecServer {

    /** The name the server gives in its handshake. */
    public static final String NAME = "factory-spec-mcp";

    static final String INSTRUCTIONS = "Reads and writes the requirements catalog of one project: "
            + "requirements/requirements.json and the spec files it includes. Every change goes through these tools, "
            + "never a hand edit of the files. Call validate_spec after each change, and refine_requirement then "
            + "requirement_reword until a requirement has no findings. project_inspect reports how the project "
            + "builds and which test frameworks it runs.";

    private SpecServer() {
    }

    /** Serve the spec tools of {@code root}, a real path, over {@code transport}, with test runs off. */
    public static McpSyncServer start(Path root, McpServerTransportProvider transport) {
        return start(root, transport, RunSettings.OFF);
    }

    /** Serve the spec tools of {@code root}, a real path, over {@code transport}, running tests as {@code settings} allow. */
    public static McpSyncServer start(Path root, McpServerTransportProvider transport, RunSettings settings) {
        return McpServer.sync(transport)
            .serverInfo(NAME, version())
            .instructions(INSTRUCTIONS)
            .capabilities(ServerCapabilities.builder().tools(false).build())
            .tools(new SpecTools(root, settings).specifications())
            .build();
    }

    /** The version this server was built as. */
    public static String version() {
        return ResourceBundle.getBundle(NAME).getString("version");
    }
}
