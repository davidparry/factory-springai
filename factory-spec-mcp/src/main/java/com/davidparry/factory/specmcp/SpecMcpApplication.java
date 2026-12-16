package com.davidparry.factory.specmcp;

import java.io.IOException;
import java.nio.file.Path;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import io.modelcontextprotocol.json.jackson3.JacksonMcpJsonMapper;
import io.modelcontextprotocol.server.transport.StdioServerTransportProvider;
import tools.jackson.databind.json.JsonMapper;

/**
 * Starts the spec MCP server on standard input and output for the project named by {@code SPEC_MCP_ROOT}.
 * Standard output carries the protocol alone; logging goes to standard error. The server stops when its
 * client closes standard input.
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
        SpecServer.start(project,
                new StdioServerTransportProvider(new JacksonMcpJsonMapper(JsonMapper.builder().build())));
        log.info("{} {} serves the spec catalog of {}", SpecServer.NAME, SpecServer.version(), project);
    }
}
