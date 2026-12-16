package com.davidparry.factory.adapter.agent;

import java.util.List;

import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

import com.davidparry.factory.adapter.cli.CliSessions;
import com.davidparry.factory.domain.memory.WorkId;

/**
 * The command tool, given only to the agents without the spec tools: the architecture survey and
 * the readiness judge. It runs in the calling session's sandbox folder. The model does not name
 * that folder: the work id on the tool context does. The folder holds the session's checkouts, so
 * a command can change a checkout's requirements catalog without the spec server, which is why an
 * agent that writes the requirements is not given it.
 */
public final class SessionCliTools {

    static final String NOT_CONFIGURED = "The session command server is not configured.";

    private final CliSessions sessions;

    public SessionCliTools(CliSessions sessions) {
        this.sessions = sessions;
    }

    /** A tool that answers that no command server is configured, for a composition test. */
    public static SessionCliTools none() {
        return new SessionCliTools(null);
    }

    @Tool(name = "run_command", description = "Run one program inside this session's sandbox directory. The working directory is that folder. A path outside it is refused. This tool does not take a directory.")
    public String runCommand(
            @ToolParam(description = "The program name. A path must stay inside the session directory.") String command,
            @ToolParam(required = false, description = "Arguments. Omit them when the program takes none.") List<String> arguments,
            ToolContext context) {
        if (this.sessions == null) {
            return NOT_CONFIGURED;
        }
        if (context == null || !(context.getContext().get(BoardTools.WORK_KEY) instanceof String work)
                || work.isBlank()) {
            return "The board is not available to this call.";
        }
        try {
            return this.sessions.run(new WorkId(work), command, arguments);
        }
        catch (IllegalArgumentException ex) {
            return ex.getMessage();
        }
    }
}
