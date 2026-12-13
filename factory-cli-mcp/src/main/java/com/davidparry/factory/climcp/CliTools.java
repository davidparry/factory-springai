package com.davidparry.factory.climcp;

import java.util.List;

import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

/**
 * The command tool. The program runs in the session directory this process was started with.
 * The caller does not name that directory, and a path outside it is refused.
 */
@Component
public class CliTools {

    private final SessionCli cli;

    public CliTools(SessionCli cli) {
        if (cli == null) {
            throw new IllegalArgumentException("The session directory is missing.");
        }
        this.cli = cli;
    }

    /**
     * Runs {@code command} with {@code arguments} inside the session directory. {@code arguments}
     * may be omitted.
     */
    @McpTool(name = "run_command", description = "Run one program inside this session's directory. The working directory is that folder. A path outside it, a path that leaves it through .., and a shell are refused. This tool cannot choose another directory.")
    public String runCommand(
            @McpToolParam(description = "The program name. A relative path must stay inside the session directory.", required = true) String command,
            @McpToolParam(description = "Arguments. Omit them when the program takes none. A path outside the session directory is refused.", required = false) List<String> arguments) {
        return this.cli.run(command, arguments);
    }
}
