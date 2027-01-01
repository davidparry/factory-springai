package com.davidparry.factory.specmcp;

import java.io.IOException;
import java.nio.file.Path;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.davidparry.factory.specmcp.project.RunSettings;

import io.modelcontextprotocol.json.jackson3.JacksonMcpJsonMapper;
import io.modelcontextprotocol.server.transport.StdioServerTransportProvider;
import tools.jackson.databind.json.JsonMapper;

/**
 * Starts the spec MCP server on standard input and output for the project named by {@code SPEC_MCP_ROOT}.
 * {@code SPEC_MCP_RUN_ENABLED}, {@code SPEC_MCP_RUN_TIMEOUT} and {@code SPEC_MCP_RUN_SANDBOX} say whether,
 * for how long, and whether in a container or on this host it may run the project's tests. Standard
 * output carries the protocol alone; logging goes to standard error. The server stops when its client
 * closes standard input.
 */
public final class SpecMcpApplication {

    private static final Logger log = LoggerFactory.getLogger(SpecMcpApplication.class);

    private SpecMcpApplication() {
    }

    public static void main(String[] args) throws IOException {
        String root = System.getenv("SPEC_MCP_ROOT");
        if (root == null || root.isBlank()) {
            log.error("SPEC_MCP_ROOT must name the project root the spec tools work on.");
            System.exit(2);
        }
        Path project = Path.of(root).toRealPath();
        RunSettings settings = RunSettings.from(System.getenv());
        SpecServer.start(project,
                new StdioServerTransportProvider(new JacksonMcpJsonMapper(JsonMapper.builder().build())), settings);
        log.info("{} {} serves the spec catalog of {}, test runs {}", SpecServer.NAME, SpecServer.version(), project,
                settings.enabled() ? "on in " + settings.sandbox() + " for up to " + settings.timeout().toSeconds()
                        + "s" : "off");
    }
}
