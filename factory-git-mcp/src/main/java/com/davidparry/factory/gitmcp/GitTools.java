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
    public String cloneRepository(String url) {
        return cloneRepository(url, null);
    }

    /**
     * Checks out {@code url}. {@code session} is the server session id, one path segment, and the
     * checkout is {@code <workspace>/<session>/<name>}. A blank session keeps
     * {@code <workspace>/<owner>/<name>}.
     */
    @McpTool(name = "clone_repository", description = "Check out a public https repository the caller names. SSH and http URLs are refused. A checkout that is already present is reused. When session is set, the checkout is <workspace>/<session>/<repository>.")
    public String cloneRepository(
            @McpToolParam(description = "Public https repository URL, such as https://github.com/owner/name", required = true) String url,
            @McpToolParam(description = "Server session id, one path segment. The checkout is <workspace>/<session>/<repository>. Omit it to use <workspace>/<owner>/<repository>.", required = false) String session) {
        return this.workspace.cloneRepository(url, session);
    }

    /** The branch and porcelain status of the checkout for {@code url}. */
    public String repositoryStatus(String url) {
        return repositoryStatus(url, null);
    }

    /** The branch and porcelain status of the checkout for {@code url} under {@code session}. */
    @McpTool(name = "repository_status", description = "Show the branch and working tree of a repository that was checked out by clone_repository. Pass the same session the clone used.")
    public String repositoryStatus(
            @McpToolParam(description = "The same public https repository URL passed to clone_repository", required = true) String url,
            @McpToolParam(description = "The same server session id passed to clone_repository, or omit it when the clone omitted it", required = false) String session) {
        return this.workspace.status(url, session);
    }

    /** Writes {@code contents} at {@code path} inside the checkout. Does not commit. */
    public String writeFile(String url, String path, String contents) {
        return writeFile(url, null, path, contents);
    }

    /** Writes {@code contents} at {@code path} inside the checkout under {@code session}. Does not commit. */
    @McpTool(name = "write_file", description = "Write a file inside the local checkout. The path must stay inside that checkout. This does not commit. Pass the same session the clone used.")
    public String writeFile(
            @McpToolParam(description = "The same public https repository URL passed to clone_repository", required = true) String url,
            @McpToolParam(description = "The same server session id passed to clone_repository, or omit it when the clone omitted it", required = false) String session,
            @McpToolParam(description = "Path relative to the checkout. A path outside it, or inside .git, is refused", required = true) String path,
            @McpToolParam(description = "The file contents to write", required = true) String contents) {
        return this.workspace.writeFile(url, session, path, contents);
    }

    /**
     * Commits the checkout when this machine can already log in to the host over SSH. Otherwise the
     * checkout stays uncommitted.
     */
    public String commit(String url, String message) {
        return commit(url, null, message);
    }

    /** Commits the checkout under {@code session} when SSH login already succeeds. Does not push. */
    @McpTool(name = "commit", description = "Commit the local checkout only when this machine can already log in to the host over SSH in batch mode. Does not push. Pass the same session the clone used.")
    public String commit(
            @McpToolParam(description = "The same public https repository URL passed to clone_repository", required = true) String url,
            @McpToolParam(description = "The same server session id passed to clone_repository, or omit it when the clone omitted it", required = false) String session,
            @McpToolParam(description = "The commit message", required = true) String message) {
        return this.workspace.commit(url, session, message);
    }
}
