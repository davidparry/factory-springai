package com.davidparry.factory.adapter.improvement;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import tools.jackson.databind.json.JsonMapper;

import com.davidparry.factory.domain.improvement.ChangeKind;
import com.davidparry.factory.domain.improvement.FileEdit;
import com.davidparry.factory.domain.improvement.Judgment;
import com.davidparry.factory.domain.improvement.PublishResult;
import com.davidparry.factory.domain.improvement.Verdict;

import static org.assertj.core.api.Assertions.assertThat;

/** A pull request is opened only for an allowlisted edit, and only when publishing is on. */
class GitHubChangePublisherTest {

    private final JsonMapper json = JsonMapper.builder().build();

    private final List<String> calls = new ArrayList<>();

    @Test
    void anAllowlistedEditOpensAPullRequest() {
        PublishResult opened = publisher(true, "token", false).open("billing",
                code("factory-core/src/main/resources/prompts/readiness.jinja", "narrower"));

        assertThat(opened.url()).isEqualTo("https://github.com/davidparry/factory-springai/pull/9");
        assertThat(opened.note()).isNull();
        assertThat(this.calls).anyMatch(call -> call.startsWith("POST /repos/davidparry/factory-springai/pulls"));
        assertThat(this.calls).noneMatch(call -> call.contains("merge"));
    }

    @Test
    void anOpenPullRequestForTheSameBranchIsLinked() {
        PublishResult opened = publisher(true, "token", true).open("billing",
                code("factory-core/src/main/resources/prompts/readiness.jinja", "narrower"));

        assertThat(opened.url()).isEqualTo("https://github.com/davidparry/factory-springai/pull/4");
        assertThat(opened.note()).isNull();
        assertThat(this.calls).noneMatch(call -> call.startsWith("POST /repos/davidparry/factory-springai/pulls"));
    }

    @Test
    void publishingOffAMissingTokenOrAForbiddenPathStoresNothing() {
        Judgment edit = code("factory-core/src/main/resources/prompts/readiness.jinja", "narrower");

        assertThat(publisher(false, "token", false).open("billing", edit).note()).isEqualTo(GitHubChangePublisher.GIT_OFF);
        assertThat(publisher(true, null, false).open("billing", edit).note())
                .isEqualTo(GitHubChangePublisher.TOKEN_MISSING);
        assertThat(publisher(true, "token", false).open("billing", code(".github/workflows/ci.yml", "no")).note())
                .isEqualTo("a path is outside the allowlist");
        assertThat(publisher(true, "token", false).open("billing", code("agents/../secrets.yml", "no")).note())
                .isEqualTo("a path is outside the allowlist");
        assertThat(this.calls).isEmpty();
    }

    @Test
    void aPacksAgentMdIsRefusedSoNoModelChangesWhenAPersonIsAsked() {
        assertThat(publisher(true, "token", false).open("billing",
                pack("factory-core/src/main/resources/agents/design.components/agent.md", "human: {}")).note())
                .isEqualTo("a path is outside the allowlist");
        assertThat(publisher(true, "token", false).open("billing",
                pack("factory-core/src/main/resources/agents/design.components/Agent.MD", "human: {}")).note())
                .isEqualTo("a path is outside the allowlist");
        assertThat(this.calls).isEmpty();
    }

    @Test
    void aPackEditOpensAPullRequestWhenPublishingIsOn() {
        PublishResult opened = publisher(true, "token", false).open("billing",
                pack("factory-core/src/main/resources/prompts/design.components.jinja", "only real ids"));

        assertThat(opened.url()).contains("/pull/9");
        assertThat(this.calls).anyMatch(call -> call.contains("factory-core/src/main/resources/prompts/design.components.jinja"));
    }

    private GitHubChangePublisher publisher(boolean enabled, String token, boolean existing) {
        return new GitHubChangePublisher(enabled, "davidparry/factory-springai", "main", "factory-github-token",
                name -> {
                    if (token == null) {
                        throw new IllegalStateException(name);
                    }
                    return token;
                }, (method, path, body, presented) -> {
                    this.calls.add(method + " " + path + (body == null ? "" : " " + body));
                    if (path.contains("/git/ref/heads/")) {
                        return "{\"object\":{\"sha\":\"abc\"}}";
                    }
                    if (path.contains("/pulls?")) {
                        return existing
                                ? "[{\"html_url\":\"https://github.com/davidparry/factory-springai/pull/4\"}]"
                                : "[]";
                    }
                    if (path.endsWith("/pulls")) {
                        return "{\"html_url\":\"https://github.com/davidparry/factory-springai/pull/9\"}";
                    }
                    return "";
                }, this.json);
    }

    private static Judgment code(String path, String content) {
        return new Judgment("readiness", Verdict.MISSED, ChangeKind.CODE, "narrow the pack",
                List.of(new FileEdit(path, content)), null);
    }

    private static Judgment pack(String path, String content) {
        return new Judgment("design.components", Verdict.MISSED, ChangeKind.PACK, "cite only real ids",
                List.of(new FileEdit(path, content)), null);
    }
}
