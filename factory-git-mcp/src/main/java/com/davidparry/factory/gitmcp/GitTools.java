package com.davidparry.factory.gitmcp;

import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

/**
 * The Git MCP tools. Each one takes the repository URL the caller passes. Nothing here chooses a
 * repository, and writing a file does not commit it.
 */
@Component
public class GitTools {

    private final GitWorkspace workspace;

    public GitTools(GitWorkspace workspace) {
        this.workspace = workspace;
    }

    /** Checks out {@code url} when it is a public https repository. */
    @McpTool(name = "clone_repository", description = "Check out a public https repository the caller names. SSH and http URLs are refused. A checkout that is already present is reused.")
    public String cloneRepository(
            @McpToolParam(description = "Public https repository URL, such as https://github.com/owner/name", required = true) String url) {
        return this.workspace.cloneRepository(url);
    }

    /** The branch and porcelain status of the checkout for {@code url}. */
    @McpTool(name = "repository_status", description = "Show the branch and working tree of a repository that was checked out by clone_repository.")
    public String repositoryStatus(
            @McpToolParam(description = "The same public https repository URL passed to clone_repository", required = true) String url) {
        return this.workspace.status(url);
    }

    /** Writes {@code contents} at {@code path} inside the checkout. Does not commit. */
    @McpTool(name = "write_file", description = "Write a file inside the local checkout. The path must stay inside that checkout. This does not commit.")
    public String writeFile(
            @McpToolParam(description = "The same public https repository URL passed to clone_repository", required = true) String url,
            @McpToolParam(description = "Path relative to the checkout. A path outside it, or inside .git, is refused", required = true) String path,
            @McpToolParam(description = "The file contents to write", required = true) String contents) {
        return this.workspace.writeFile(url, path, contents);
    }

    /**
     * Commits the checkout when this machine can already log in to the host over SSH. Otherwise the
     * checkout stays uncommitted.
     */
    @McpTool(name = "commit", description = "Commit the local checkout only when this machine can already log in to the host over SSH in batch mode. Does not push.")
    public String commit(
            @McpToolParam(description = "The same public https repository URL passed to clone_repository", required = true) String url,
            @McpToolParam(description = "The commit message", required = true) String message) {
        return this.workspace.commit(url, message);
    }
}
