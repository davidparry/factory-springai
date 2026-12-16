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
                code("agents/readiness/system.md", "narrower"));

        assertThat(opened.url()).isEqualTo("https://github.com/davidparry/factory-springai/pull/9");
        assertThat(opened.note()).isNull();
        assertThat(this.calls).anyMatch(call -> call.startsWith("POST /repos/davidparry/factory-springai/pulls"));
        assertThat(this.calls).noneMatch(call -> call.contains("merge"));
    }

    @Test
    void anOpenPullRequestForTheSameBranchIsLinked() {
        PublishResult opened = publisher(true, "token", true).open("billing",
                code("agents/readiness/system.md", "narrower"));

        assertThat(opened.url()).isEqualTo("https://github.com/davidparry/factory-springai/pull/4");
        assertThat(opened.note()).isNull();
        assertThat(this.calls).noneMatch(call -> call.startsWith("POST /repos/davidparry/factory-springai/pulls"));
    }

    @Test
    void publishingOffAMissingTokenOrAForbiddenPathStoresNothing() {
        Judgment edit = code("agents/readiness/system.md", "narrower");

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
                pack("agents/design.components/agent.md", "human: {}")).note())
                .isEqualTo("a path is outside the allowlist");
        assertThat(publisher(true, "token", false).open("billing",
                pack("agents/design.components/Agent.MD", "human: {}")).note())
                .isEqualTo("a path is outside the allowlist");
        assertThat(this.calls).isEmpty();
    }

    @Test
    void aPackEditOpensAPullRequestWhenPublishingIsOn() {
        PublishResult opened = publisher(true, "token", false).open("billing",
                pack("agents/design.components/system.md", "only real ids"));

        assertThat(opened.url()).contains("/pull/9");
        assertThat(this.calls).anyMatch(call -> call.contains("agents/design.components/system.md"));
    }

    @Test
    void aJudgmentWithoutFilesOrABaseBranchToReadOpensNothing() {
        assertThat(publisher(true, "token", false).open("billing", new Judgment("readiness", Verdict.MISSED,
                ChangeKind.CODE, "narrow the pack", List.of(), null)).note())
                .isEqualTo("the judgment has no file to publish");
        assertThat(publisher((method, path, body, token) -> {
            this.calls.add(method + " " + path);
            return null;
        }).open("billing", code("agents/readiness/system.md", "narrower")).note())
                .isEqualTo("the base branch could not be read");
        assertThat(this.calls).containsExactly("GET /repos/davidparry/factory-springai/git/ref/heads/main");
    }

    @Test
    void aPullRequestGitHubDescribesWithoutAUrlIsNotLinked() {
        assertThat(publisher(github("[{\"number\":4}]", "{}")).open("billing",
                code("agents/readiness/system.md", "narrower")).note())
                .as("the open one").isEqualTo("GitHub did not return a pull request url");
        assertThat(publisher(github("", "{\"number\":9}")).open("billing",
                code("agents/readiness/system.md", "narrower")).note())
                .as("the new one").isEqualTo("GitHub did not return a pull request url");
    }

    @Test
    void aFileAlreadyOnTheBranchIsUpdatedFromItsSha() {
        publisher(github("[]", "{\"html_url\":\"https://github.com/davidparry/factory-springai/pull/9\"}"))
                .open("billing", code("agents/readiness/system.md", "narrower"));

        assertThat(this.calls).anyMatch(call -> call.startsWith("PUT /repos/davidparry/factory-springai/contents/")
                && call.contains("\"sha\":\"def\""));
    }

    @Test
    void onlyFactoryCodeApplicationYamlAndPackPagesUnderTheCapAreAllowed() {
        assertThat(GitHubChangePublisher.allowed(List.of(
                new FileEdit("factory-core/src/main/java/com/davidparry/factory/Gate.java", "class Gate {}"),
                new FileEdit("factory-app/src/main/resources/application.yml", "factory: {}")))).isTrue();
        for (String refused : List.of("/agents/readiness/system.md", "agents\\readiness\\system.md",
                "agents//readiness/system.md", "factory-core/src/main/java/notes.txt",
                "factory-app/src/main/resources/application.properties", "agents/readiness/notes.txt")) {
            assertThat(GitHubChangePublisher.allowed(List.of(new FileEdit(refused, "x")))).as(refused).isFalse();
        }
        assertThat(GitHubChangePublisher.allowed(List.of(new FileEdit("agents/readiness/system.md",
                "x".repeat(GitHubChangePublisher.MAX_FILE_CHARS + 1))))).as("over the cap").isFalse();
    }

    @Test
    void codeThatChecksTheFactorysWorkIsNotOneItMayChange() {
        String factory = "factory-core/src/main/java/com/davidparry/factory/";
        for (String refused : List.of(factory + "domain/design/DesignGuard.java",
                factory + "domain/readiness/CatalogGuard.java", factory + "adapter/llm/CostGuard.java",
                factory + "domain/run/humangate.java", factory + "adapter/improvement/LocalChangeBranch.java",
                factory + "adapter/agent/SpecSessions.java", factory + "config/AgentConfig.java")) {
            assertThat(GitHubChangePublisher.allowed(List.of(new FileEdit(refused, "class X {}")))).as(refused)
                    .isFalse();
        }
        assertThat(GitHubChangePublisher.allowed(List.of(new FileEdit(factory + "adapter/agent/PackAgent.java",
                "class PackAgent {}")))).as("an agent's own code").isTrue();
        assertThat(GitHubChangePublisher.allowed(List.of(new FileEdit(factory + "config/AgentConfigs.java",
                "class AgentConfigs {}")))).as("a file is named whole").isTrue();
    }

    @Test
    void aLongBranchIsCutAndAnOlderRowsShortNoteGetsTheWholeWarning() {
        assertThat(GitHubChangePublisher.branch("w".repeat(100), "readiness")).hasSize(80).startsWith("improve/www");
        assertThat(GitHubChangePublisher.branch("billing", "design.components"))
                .isEqualTo("improve/billing/design-components");
        assertThat(GitHubChangePublisher.remoteWarning("the GitHub token is missing"))
                .isEqualTo(GitHubChangePublisher.TOKEN_MISSING);
        assertThat(GitHubChangePublisher.remoteWarning("git publishing is off")).isEqualTo(GitHubChangePublisher.GIT_OFF);
        assertThat(GitHubChangePublisher.remoteWarning("GitHub down")).isEqualTo("GitHub down");
    }

    /** GitHub with base sha {@code abc}, the file at sha {@code def}, and these answers for the pull requests. */
    private GitHubChangePublisher.GitHubClient github(String openPulls, String created) {
        return (method, path, body, token) -> {
            this.calls.add(method + " " + path + (body == null ? "" : " " + body));
            if (path.contains("/git/ref/heads/")) {
                return "{\"object\":{\"sha\":\"abc\"}}";
            }
            if (path.contains("/pulls?")) {
                return openPulls;
            }
            if (path.endsWith("/pulls")) {
                return created;
            }
            if ("GET".equals(method) && path.contains("/contents/")) {
                return "{\"sha\":\"def\"}";
            }
            return "";
        };
    }

    private GitHubChangePublisher publisher(GitHubChangePublisher.GitHubClient client) {
        return new GitHubChangePublisher(true, "davidparry/factory-springai", "main", "factory-github-token",
                name -> "token", client, this.json);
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
