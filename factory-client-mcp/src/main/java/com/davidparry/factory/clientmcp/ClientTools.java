package com.davidparry.factory.clientmcp;

import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

/**
 * The client MCP tool. It answers with the project URLs mapped to the letters before the colon
 * in the client id. It does not check a repository out.
 */
@Component
public class ClientTools {

    private final ClientProjects projects;

    public ClientTools(ClientProjects projects) {
        if (projects == null) {
            throw new IllegalArgumentException("The project map is missing.");
        }
        this.projects = projects;
    }

    /** The project URLs for {@code clientId}, one per line. */
    @McpTool(name = "repositories_for_client", description = "The project URLs for a client id. The letters before the colon, as in CL:01, select every project mapped for that prefix.")
    public String repositoriesForClient(
            @McpToolParam(description = "Client id whose prefix is the letters before the first colon, such as CL:01", required = true) String clientId) {
        return this.projects.repositories(clientId);
    }
}
