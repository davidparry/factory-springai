package com.davidparry.factory.adapter.improvement;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import com.davidparry.factory.domain.improvement.FileEdit;
import com.davidparry.factory.domain.improvement.Judgment;
import com.davidparry.factory.domain.improvement.PublishResult;
import com.davidparry.factory.domain.run.SecretSource;

/**
 * Opens a pull request on GitHub for an allowlisted edit. It never merges. A disabled publisher, a
 * missing token, a path outside the allowlist, or a file over the size cap returns a note and the
 * judgment stays stored. The local branch is a separate step; this publisher only talks to GitHub.
 */
public final class GitHubChangePublisher implements ImprovementWorker.ChangePublisher {

    /** The largest file a judgment may write, in characters. */
    static final int MAX_FILE_CHARS = 20_000;

    /** Stored when {@code factory.improvement.git.enabled} is false. */
    static final String GIT_OFF = "No pull request can be completed on the remote because git publishing is off.";

    /** Stored when the token secret does not resolve. */
    static final String TOKEN_MISSING =
            "No pull request can be completed on the remote because the GitHub token is missing.";

    /**
     * The note a run should show for a remote that was never configured. Older rows stored the
     * short form; this returns the warning those rows should carry.
     */
    static String remoteWarning(String note) {
        if ("git publishing is off".equals(note)) {
            return GIT_OFF;
        }
        if ("the GitHub token is missing".equals(note)) {
            return TOKEN_MISSING;
        }
        return note;
    }

    private final boolean enabled;

    private final String repository;

    private final String base;

    private final String tokenSecret;

    private final SecretSource secrets;

    private final GitHubClient client;

    private final JsonMapper json;

    public GitHubChangePublisher(boolean enabled, String repository, String base, String tokenSecret,
            SecretSource secrets, GitHubClient client, JsonMapper json) {
        this.enabled = enabled;
        this.repository = Objects.requireNonNull(repository, "repository");
        this.base = Objects.requireNonNull(base, "base");
        this.tokenSecret = Objects.requireNonNull(tokenSecret, "tokenSecret");
        this.secrets = Objects.requireNonNull(secrets, "secrets");
        this.client = Objects.requireNonNull(client, "client");
        this.json = Objects.requireNonNull(json, "json");
    }

    /** A publisher that never opens a pull request. */
    public static GitHubChangePublisher disabled() {
        return new GitHubChangePublisher(false, "davidparry/factory-springai", "main", "factory-github-token",
                name -> {
                    throw new IllegalStateException(name);
                }, (method, path, body, token) -> "", JsonMapper.builder().build());
    }

    @Override
    public PublishResult open(String work, Judgment judgment) {
        if (!this.enabled) {
            return PublishResult.skipped(GIT_OFF);
        }
        if (judgment.edits().isEmpty()) {
            return PublishResult.skipped("the judgment has no file to publish");
        }
        if (!allowed(judgment.edits())) {
            return PublishResult.skipped("a path is outside the allowlist");
        }
        String token;
        try {
            token = this.secrets.resolve(this.tokenSecret);
        }
        catch (RuntimeException ex) {
            return PublishResult.skipped(TOKEN_MISSING);
        }
        String branch = branch(work, judgment.agent());
        String owner = this.repository.substring(0, this.repository.indexOf('/'));
        JsonNode baseRef = read("/repos/" + this.repository + "/git/ref/heads/" + this.base, token);
        String sha = baseRef.path("object").path("sha").asString();
        if (sha.isBlank()) {
            return PublishResult.skipped("the base branch could not be read");
        }
        JsonNode existing = read("/repos/" + this.repository + "/pulls?head=" + owner + ":" + branch + "&state=open",
                token);
        if (existing.isArray() && !existing.isEmpty()) {
            String existingUrl = existing.get(0).path("html_url").asString();
            return existingUrl.isBlank() ? PublishResult.skipped("GitHub did not return a pull request url")
                    : PublishResult.opened(existingUrl);
        }
        ObjectNode ref = this.json.createObjectNode();
        ref.put("ref", "refs/heads/" + branch);
        ref.put("sha", sha);
        this.client.request("POST", "/repos/" + this.repository + "/git/refs", ref.toString(), token);
        for (FileEdit edit : judgment.edits()) {
            putFile(branch, edit, token);
        }
        ObjectNode pull = this.json.createObjectNode();
        pull.put("title", "Improve " + judgment.agent() + " after " + work);
        pull.put("head", branch);
        pull.put("base", this.base);
        pull.put("body", judgment.suggestion());
        JsonNode opened = this.json.readTree(
                this.client.request("POST", "/repos/" + this.repository + "/pulls", pull.toString(), token));
        String url = opened.path("html_url").asString();
        return url.isBlank() ? PublishResult.skipped("GitHub did not return a pull request url")
                : PublishResult.opened(url);
    }

    private void putFile(String branch, FileEdit edit, String token) {
        String path = "/repos/" + this.repository + "/contents/" + edit.path();
        JsonNode current = read(path + "?ref=" + branch, token);
        ObjectNode body = this.json.createObjectNode();
        body.put("message", "Improve " + edit.path());
        body.put("content", Base64.getEncoder().encodeToString(edit.content().getBytes(StandardCharsets.UTF_8)));
        body.put("branch", branch);
        if (!current.path("sha").asString().isBlank()) {
            body.put("sha", current.path("sha").asString());
        }
        this.client.request("PUT", path, body.toString(), token);
    }

    private JsonNode read(String path, String token) {
        String body = this.client.request("GET", path, null, token);
        if (body == null || body.isBlank()) {
            return this.json.createObjectNode();
        }
        return this.json.readTree(body);
    }

    /**
     * A code or configuration path the factory itself may change. Workflow files, secrets and a
     * pack's {@code agent.md}, which holds the rules that ask a person, are refused.
     */
    public static boolean allowed(List<FileEdit> edits) {
        for (FileEdit edit : edits) {
            String path = edit.path();
            if (path.contains("..") || path.startsWith("/") || path.contains("\\") || path.contains("//")) {
                return false;
            }
            if (edit.content().length() > MAX_FILE_CHARS) {
                return false;
            }
            boolean code = path.startsWith("factory-core/src/main/java/") && path.endsWith(".java");
            boolean config = path.startsWith("factory-app/src/main/resources/application") && path.endsWith(".yml");
            boolean pack = path.startsWith("agents/") && path.endsWith(".md") && !manifest(path);
            if (!code && !config && !pack) {
                return false;
            }
        }
        return !edits.isEmpty();
    }

    /** In any case: on a case-insensitive checkout, {@code Agent.md} is the same file. */
    private static boolean manifest(String path) {
        return path.toLowerCase(Locale.ROOT).endsWith("/agent.md");
    }

    static String branch(String work, String agent) {
        String raw = "improve/" + sanitize(work) + "/" + sanitize(agent);
        return raw.length() <= 80 ? raw : raw.substring(0, 80);
    }

    private static String sanitize(String value) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            out.append(Character.isLetterOrDigit(c) ? c : '-');
        }
        return out.toString();
    }

    /** One GitHub API call. {@code body} is null for a GET. */
    public interface GitHubClient {

        String request(String method, String path, String body, String token);
    }
}
