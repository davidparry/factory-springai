package com.davidparry.factory.adapter.improvement;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.attribute.PosixFilePermission;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Set;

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

    private static final String CODE = "factory-core/src/main/java/com/davidparry/factory/Gate.java";

    private static final String SOURCE = "package com.davidparry.factory; class Gate {}";

    private static final String PACK = "factory-core/src/main/resources/agents/design-components/system.md";

    private final JsonMapper json = JsonMapper.builder().build();

    private final List<String> calls = new ArrayList<>();

    @Test
    void anAllowlistedEditOpensAPullRequest() {
        PublishResult opened = publisher(true, "token", false).open("billing",
                code(CODE, SOURCE));

        assertThat(opened.url()).isEqualTo("https://github.com/davidparry/factory-springai/pull/9");
        assertThat(opened.note()).isNull();
        assertThat(this.calls).anyMatch(call -> call.startsWith("POST /repos/davidparry/factory-springai/pulls"));
        assertThat(this.calls).noneMatch(call -> call.contains("merge"));
    }

    @Test
    void anOpenPullRequestForTheSameBranchIsLinked() {
        PublishResult opened = publisher(true, "token", true).open("billing",
                code(CODE, SOURCE));

        assertThat(opened.url()).isEqualTo("https://github.com/davidparry/factory-springai/pull/4");
        assertThat(opened.note()).isNull();
        assertThat(this.calls).noneMatch(call -> call.startsWith("POST /repos/davidparry/factory-springai/pulls"));
    }

    @Test
    void publishingOffAMissingTokenOrAForbiddenPathStoresNothing() {
        Judgment edit = code(CODE, SOURCE);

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
                pack("factory-core/src/main/resources/agents/design-components/agent.md", "human: {}")).note())
                .isEqualTo("a path is outside the allowlist");
        assertThat(publisher(true, "token", false).open("billing",
                pack("factory-core/src/main/resources/agents/design-components/Agent.MD", "human: {}")).note())
                .isEqualTo("a path is outside the allowlist");
        assertThat(this.calls).isEmpty();
    }

    @Test
    void aPackEditOpensAPullRequestWhenPublishingIsOn() {
        PublishResult opened = publisher(true, "token", false).open("billing",
                pack(PACK, "only real ids"));

        assertThat(opened.url()).contains("/pull/9");
        assertThat(this.calls).anyMatch(call -> call.contains(PACK + "?ref=abc"));
        assertThat(this.calls).anyMatch(call -> call.startsWith("PUT ") && call.contains("\"sha\":\"def\""));
    }

    @Test
    void aPackFileMissingFromTheRemoteBaseNeverCreatesABranchOrPullRequest() {
        PublishResult result = publisher((method, path, body, token) -> {
            this.calls.add(method + " " + path);
            return path.contains("/git/ref/heads/") ? "{\"object\":{\"sha\":\"abc\"}}" : null;
        }).open("billing", pack(PACK, "only real ids"));

        assertThat(result.note()).isEqualTo("the pack file is missing from the base branch");
        assertThat(this.calls).hasSize(2).allMatch(call -> call.startsWith("GET "));
    }

    @Test
    void wrongTreeWrongOwnerAndInventedPackFilesNeverReachGitHub() {
        for (String path : List.of("agents/design-components/system.md",
                "factory-core/src/main/resources/agents/design.components/system.md",
                "factory-core/src/main/resources/agents/readiness/system.md",
                "factory-core/src/main/resources/agents/design-components/skills/new.md")) {
            assertThat(publisher(true, "token", false).open("billing", pack(path, "product instructions")).note())
                    .as(path).isEqualTo("a path is outside the allowlist");
        }
        assertThat(publisher(true, "token", false).open("billing", code(PACK, SOURCE)).note())
                .isEqualTo("a path is outside the allowlist");
        assertThat(this.calls).isEmpty();
    }

    @Test
    void aJudgmentWithoutFilesOrABaseBranchToReadOpensNothing() {
        assertThat(publisher(true, "token", false).open("billing", new Judgment("readiness", Verdict.MISSED,
                ChangeKind.CODE, "narrow the pack", List.of(), null)).note())
                .isEqualTo("the judgment has no file to publish");
        assertThat(publisher((method, path, body, token) -> {
            this.calls.add(method + " " + path);
            return null;
        }).open("billing", code(CODE, SOURCE)).note())
                .isEqualTo("the base branch could not be read");
        assertThat(this.calls).containsExactly("GET /repos/davidparry/factory-springai/git/ref/heads/trunk");
    }

    @Test
    void aPullRequestGitHubDescribesWithoutAUrlIsNotLinked() {
        assertThat(publisher(github("[{\"number\":4}]", "{}")).open("billing",
                code(CODE, SOURCE)).note())
                .as("the open one").isEqualTo("GitHub did not return a pull request url");
        assertThat(publisher(github("", "{\"number\":9}")).open("billing",
                code(CODE, SOURCE)).note())
                .as("the new one").isEqualTo("GitHub did not return a pull request url");
    }

    @Test
    void aFileAlreadyOnTheBranchIsUpdatedFromItsSha() {
        publisher(github("[]", "{\"html_url\":\"https://github.com/davidparry/factory-springai/pull/9\"}"))
                .open("billing", code(CODE, SOURCE));

        assertThat(this.calls).anyMatch(call -> call.startsWith("PUT /repos/davidparry/factory-springai/contents/")
                && call.contains("\"sha\":\"def\""));
    }

    @Test
    void onlyFactoryCodeApplicationYamlAndPackPagesUnderTheCapAreAllowed() {
        assertThat(GitHubChangePublisher.allowed(List.of(
                new FileEdit(CODE, SOURCE),
                new FileEdit("factory-app/src/main/resources/application.yml", "factory: {}")))).isTrue();
        for (String refused : List.of("/agents/readiness/system.md", "agents\\readiness\\system.md",
                "agents//readiness/system.md", "factory-core/src/main/java/notes.txt",
                "factory-app/src/main/resources/application.properties", "agents/readiness/notes.txt")) {
            assertThat(GitHubChangePublisher.allowed(List.of(new FileEdit(refused, "x")))).as(refused).isFalse();
        }
        assertThat(GitHubChangePublisher.allowed(List.of(new FileEdit(PACK,
                "x".repeat(GitHubChangePublisher.MAX_FILE_CHARS + 1))))).as("over the cap").isFalse();
        assertThat(GitHubChangePublisher.allowed(List.of(new FileEdit(
                "factory-core/src/main/java/com/example/petstore/Pet.java", "package com.example.petstore; class Pet {}"))))
                .isFalse();
        assertThat(GitHubChangePublisher.allowed(List.of(new FileEdit(CODE, "package com.example.petstore; class Pet {}"))))
                .isFalse();
        assertThat(publisher(true, "token", false).open("billing", pack(PACK, """
                # PetCatalog implementation

                ```java
                public class PetCatalog {
                    public boolean contains(String name) { return false; }
                }
                ```
                """)).note()).isEqualTo("a path is outside the allowlist");
        assertThat(this.calls).isEmpty();
        assertThat(GitHubChangePublisher.allowed(List.of(new FileEdit(PACK,
                "Check the declaration, e.g. `class PetCatalog { ... }`.")))).isTrue();
        assertThat(GitHubChangePublisher.allowed(List.of(
                new FileEdit(CODE, SOURCE), new FileEdit(CODE, SOURCE)))).isFalse();
        assertThat(GitHubChangePublisher.allowed(List.of(new FileEdit(
                "factory-core/src/main/java/com/davidparry/factory/./Gate.java", SOURCE)))).isFalse();
        assertThat(GitHubChangePublisher.allowed(List.of(new FileEdit(
                "factory-core/src/main/java/com/davidparry/factory/notes.txt", SOURCE)))).isFalse();
        assertThat(GitHubChangePublisher.allowed(List.of(new FileEdit(CODE,
                "package com.davidparry.factory; class Gate {}\npackage com.davidparry.factory; class Other {}"))))
                .isFalse();
        assertThat(GitHubChangePublisher.allowed("design.components", ChangeKind.PACK,
                List.of(new FileEdit(PACK, "only real ids")), Set.of(PACK))).isTrue();
        assertThat(GitHubChangePublisher.allowed("design.components", ChangeKind.PACK,
                List.of(new FileEdit(PACK, "only real ids")), Set.of())).isFalse();
        assertThat(GitHubChangePublisher.allowed("design.components", ChangeKind.PACK,
                List.of(new FileEdit(CODE, SOURCE)), Set.of(CODE))).isFalse();
        assertThat(GitHubChangePublisher.packPath(PACK)).isTrue();
        assertThat(GitHubChangePublisher.packPath("agents/design-components/system.md")).isFalse();
        assertThat(GitHubChangePublisher.packPath(
                "factory-core/src/main/resources/agents/readiness/system.md")).isFalse();
        assertThat(GitHubChangePublisher.packPath(
                "factory-core/src/main/resources/agents/design-components/agent.md")).isFalse();
        assertThat(GitHubChangePublisher.packPath(
                "factory-core/src/main/resources/agents/design-components/skills/agent.md")).isFalse();
        assertThat(GitHubChangePublisher.allowed(List.of(new FileEdit(
                "factory-core/src/main/resources/agents/design-components/skills/agent.md", "human: {}")))).isFalse();
    }

    @Test
    void aPackDirectoryOrABlankShaIsMissingAndANewFileIsPutWithoutASha() {
        assertThat(publisher((method, path, body, token) -> {
            this.calls.add(method + " " + path);
            if (path.contains("/git/ref/heads/")) {
                return "{\"object\":{\"sha\":\"abc\"}}";
            }
            return "{\"type\":\"dir\",\"sha\":\"def\"}";
        }).open("billing", pack(PACK, "only real ids")).note())
                .isEqualTo("the pack file is missing from the base branch");
        assertThat(publisher((method, path, body, token) -> {
            this.calls.add(method + " " + path);
            if (path.contains("/git/ref/heads/")) {
                return "{\"object\":{\"sha\":\"abc\"}}";
            }
            return "{\"type\":\"file\",\"sha\":\"\"}";
        }).open("billing", pack(PACK, "only real ids")).note())
                .isEqualTo("the pack file is missing from the base branch");

        publisher((method, path, body, token) -> {
            this.calls.add(method + " " + path + (body == null ? "" : " " + body));
            if (path.contains("/git/ref/heads/")) {
                return "{\"object\":{\"sha\":\"abc\"}}";
            }
            if (path.contains("/pulls?")) {
                return "[]";
            }
            if (path.endsWith("/pulls")) {
                return "{\"html_url\":\"https://github.com/davidparry/factory-springai/pull/9\"}";
            }
            return "{}";
        }).open("billing", code(CODE, SOURCE));
        assertThat(this.calls).anyMatch(call -> call.startsWith("PUT ") && !call.contains("\"sha\":"));
    }

    @Test
    void codeThatChecksTheFactorysWorkIsNotOneItMayChange() {
        String factory = "factory-core/src/main/java/com/davidparry/factory/";
        for (String refused : List.of(factory + "domain/design/DesignGuard.java",
                factory + "domain/readiness/CatalogGuard.java", factory + "adapter/llm/CostGuard.java",
                factory + "domain/delivery/DeliveryChecks.java", factory + "domain/delivery/DeliveryBuild.java",
                factory + "adapter/graph/DeliverySteps.java",
                factory + "domain/run/humangate.java", factory + "adapter/improvement/LocalChangeBranch.java",
                factory + "adapter/agent/SpecSessions.java", factory + "config/AgentConfig.java",
                factory + "adapter/graph/GraphImprovementWorkflow.java")) {
            String pkg = refused.substring("factory-core/src/main/java/".length(), refused.lastIndexOf('/'))
                    .replace('/', '.');
            assertThat(GitHubChangePublisher.allowed(List.of(new FileEdit(refused, "package " + pkg + "; class X {}")))).as(refused)
                    .isFalse();
        }
        assertThat(GitHubChangePublisher.allowed(List.of(new FileEdit(factory + "adapter/agent/PackAgent.java",
                "package com.davidparry.factory.adapter.agent; class PackAgent {}")))).as("an agent's own code").isTrue();
        assertThat(GitHubChangePublisher.allowed(List.of(new FileEdit(factory + "config/AgentConfigs.java",
                "package com.davidparry.factory.config; class AgentConfigs {}")))).as("configuration").isFalse();
        assertThat(GitHubChangePublisher.allowed(List.of(new FileEdit(factory + "adapter/graph/FactoryRoute.java",
                "package com.davidparry.factory.adapter.graph; class FactoryRoute {}")))).isFalse();
        assertThat(GitHubChangePublisher.allowed(List.of(new FileEdit(factory + "domain/run/KillSwitch.java",
                "package com.davidparry.factory.domain.run; class KillSwitch {}")))).isFalse();
        assertThat(GitHubChangePublisher.allowed(List.of(new FileEdit(factory + "adapter/llm/TokenEstimators.java",
                "package com.davidparry.factory.adapter.llm; class TokenEstimators {}")))).isFalse();
        assertThat(GitHubChangePublisher.allowed(List.of(new FileEdit(factory + "adapter/readiness/ApplicationSources.java",
                "package com.davidparry.factory.adapter.readiness; class ApplicationSources {}")))).isFalse();
        assertThat(GitHubChangePublisher.allowed(List.of(new FileEdit(
                "factory-core/src/main/resources/agents/readiness/system.md", "cite")))).isFalse();
        assertThat(GitHubChangePublisher.allowed(List.of(new FileEdit(
                "factory-core/src/main/resources/agents/quality.judge/system.md", "judge")))).isFalse();
        assertThat(GitHubChangePublisher.allowed(List.of(new FileEdit(
                "factory-core/src/main/resources/agents/security.review/system.md", "review")))).isFalse();
    }

    @Test
    void aConfigurationEditKeepsTheProtectedKeys() throws Exception {
        String current = currentApplication();
        String kept = current.replace("max-per-file: 20", "max-per-file: 21");
        String dropped = current.replace("kill-switch: false", "kill-switch: true");

        assertThat(GitHubChangePublisher.configurationKeeps(current, kept)).isTrue();
        assertThat(GitHubChangePublisher.configurationKeeps(current, dropped)).isFalse();
        assertThat(GitHubChangePublisher.configurationKeeps(current, "factory: {}")).isFalse();
        assertThat(GitHubChangePublisher.configurationKeeps("", kept)).isFalse();
        assertThat(GitHubChangePublisher.configurationKeeps(current, "")).isFalse();
        assertThat(GitHubChangePublisher.configurationKeeps(":\n- [", kept)).isFalse();
        assertThat(GitHubChangePublisher.configurationKeeps("factory: just-a-string\n", kept)).isFalse();
        assertThat(GitHubChangePublisher.configurationKeeps("logging:\n  level: INFO\n",
                "logging:\n  level: DEBUG\n")).isTrue();
        assertThat(GitHubChangePublisher.allowed(new Judgment("design.components", Verdict.MISSED,
                ChangeKind.CONFIGURATION, "raise the catalog",
                List.of(new FileEdit("factory-app/src/main/resources/application.yml", kept)), null))).isTrue();
        assertThat(GitHubChangePublisher.allowed(new Judgment("design.components", Verdict.MISSED,
                ChangeKind.CONFIGURATION, "open the kill switch",
                List.of(new FileEdit("factory-app/src/main/resources/application.yml", dropped)), null))).isFalse();
        assertThat(GitHubChangePublisher.configurationEdit(
                new FileEdit("factory-app/src/main/resources/application.yml", kept))).isTrue();
        assertThat(GitHubChangePublisher.configurationEdit(new FileEdit(CODE, SOURCE))).isTrue();
        assertThat(GitHubChangePublisher.reviewerPack("notes.md")).isFalse();
        assertThat(GitHubChangePublisher.reviewerPack(
                "factory-core/src/main/resources/agents/architecture.review/system.md")).isTrue();
        assertThat(GitHubChangePublisher.reviewerPack(
                "factory-core/src/main/resources/agents/readiness")).isTrue();
        assertThat(GitHubChangePublisher.reviewerPack(
                "factory-core/src/main/resources/agents/tests.red-review/system.md")).isTrue();
        assertThat(GitHubChangePublisher.reviewerPack(
                "factory-core/src/main/resources/agents/development.validate/system.md")).isTrue();
        assertThat(GitHubChangePublisher.reviewerPack(
                "factory-core/src/main/resources/agents/improvement.triage/system.md")).isTrue();
        assertThat(GitHubChangePublisher.configurationHolds(code(CODE, SOURCE), path -> "")).isTrue();
        assertThat(GitHubChangePublisher.configurationHolds(new Judgment("design.components", Verdict.MISSED,
                ChangeKind.CONFIGURATION, "raise the catalog",
                List.of(new FileEdit("factory-app/src/main/resources/application.yml", kept)), null),
                path -> current)).isTrue();
        assertThat(GitHubChangePublisher.configurationHolds(new Judgment("design.components", Verdict.MISSED,
                ChangeKind.CONFIGURATION, "open the kill switch",
                List.of(new FileEdit("factory-app/src/main/resources/application.yml", dropped)), null),
                path -> current)).isFalse();
        assertThat(GitHubChangePublisher.configurationHolds(new Judgment("design.components", Verdict.MISSED,
                ChangeKind.CONFIGURATION, "not yaml",
                List.of(new FileEdit(CODE, SOURCE)), null), path -> current)).isFalse();
        assertThat(GitHubChangePublisher.configurationKeeps(null, kept)).isFalse();
        assertThat(GitHubChangePublisher.configurationKeeps("~\n", "~\n")).isTrue();
        assertThat(GitHubChangePublisher.configurationKeeps("factory:\n  admin: null\nlogging:\n  level: INFO\n",
                "factory:\n  admin: null\nlogging:\n  level: DEBUG\n")).isTrue();
        assertThat(GitHubChangePublisher.installedPackPaths("")).isEmpty();
        assertThat(GitHubChangePublisher.installedPackPaths("improvement.draft")).isEmpty();
        assertThat(GitHubChangePublisher.allowed("", ChangeKind.CODE, List.of(new FileEdit(CODE, SOURCE)), Set.of()))
                .isFalse();
        assertThat(GitHubChangePublisher.allowed("improvement.draft", ChangeKind.CODE,
                List.of(new FileEdit(CODE, SOURCE)), Set.of())).isFalse();
        assertThat(GitHubChangePublisher.allowed("design.components", ChangeKind.INSTRUCTION,
                List.of(new FileEdit(CODE, SOURCE)), Set.of())).isFalse();
        assertThat(GitHubChangePublisher.allowed("design.components", ChangeKind.CONFIGURATION,
                List.of(new FileEdit(CODE, SOURCE)), Set.of())).isFalse();
        assertThat(GitHubChangePublisher.diskConfig("no-such-factory-application.yml")).isEmpty();
        java.nio.file.Path sealed = Files.createTempFile("factory-application", ".yml");
        Files.writeString(sealed, "logging:\n  level: INFO\n");
        Files.setPosixFilePermissions(sealed, Set.of());
        try {
            assertThat(GitHubChangePublisher.diskConfig(sealed.toString())).isEmpty();
        }
        finally {
            Files.setPosixFilePermissions(sealed, Set.of(PosixFilePermission.OWNER_READ,
                    PosixFilePermission.OWNER_WRITE));
            Files.deleteIfExists(sealed);
        }
    }

    @Test
    void aConfigurationEditOpensAPullRequestOnlyWhenTheRemoteKeepsTheProtectedKeys() throws Exception {
        String current = currentApplication();
        String kept = current.replace("max-per-file: 20", "max-per-file: 21");
        String dropped = current.replace("kill-switch: false", "kill-switch: true");
        Judgment edit = new Judgment("design.components", Verdict.MISSED, ChangeKind.CONFIGURATION, "raise the catalog",
                List.of(new FileEdit("factory-app/src/main/resources/application.yml", kept)), null);

        PublishResult opened = publisher(remoteYaml(current)).open("billing", edit);
        assertThat(opened.url()).contains("/pull/9");

        PublishResult blank = publisher(remoteYaml(null)).open("billing", edit);
        assertThat(blank.url()).contains("/pull/9");

        PublishResult refused = publisher(remoteYaml(dropped)).open("billing", edit);
        assertThat(refused.note()).isEqualTo("a path is outside the allowlist");

        PublishResult broken = publisher((method, path, body, token) -> {
            this.calls.add(method + " " + path);
            if (path.contains("/contents/") && path.contains("?ref=trunk")) {
                return "{\"content\":\"%%%\"}";
            }
            if (path.contains("/git/ref/heads/")) {
                return "{\"object\":{\"sha\":\"abc\"}}";
            }
            if (path.contains("/pulls?")) {
                return "[]";
            }
            if (path.endsWith("/pulls")) {
                return "{\"html_url\":\"https://github.com/davidparry/factory-springai/pull/9\"}";
            }
            if ("GET".equals(method) && path.contains("/contents/")) {
                return "{\"type\":\"file\",\"sha\":\"def\"}";
            }
            return "";
        }).open("billing", edit);
        assertThat(broken.note()).isEqualTo("a path is outside the allowlist");

        PublishResult thrown = publisher((method, path, body, token) -> {
            if (path.contains("/contents/") && path.contains("application.yml")) {
                throw new IllegalStateException("github down");
            }
            return "";
        }).open("billing", edit);
        assertThat(thrown.note()).isEqualTo("a path is outside the allowlist");
    }

    private GitHubChangePublisher.GitHubClient remoteYaml(String yaml) {
        String encoded = yaml == null ? ""
                : Base64.getEncoder().encodeToString(yaml.getBytes(StandardCharsets.UTF_8));
        String wrapped = encoded.isEmpty() ? "" : encoded.substring(0, 8) + "\\n" + encoded.substring(8);
        return (method, path, body, token) -> {
            this.calls.add(method + " " + path + (body == null ? "" : " " + body));
            if (path.contains("/contents/") && path.contains("application.yml") && path.contains("?ref=trunk")) {
                return yaml == null ? "{\"type\":\"file\",\"sha\":\"def\"}"
                        : "{\"type\":\"file\",\"sha\":\"def\",\"content\":\"" + wrapped + "\"}";
            }
            if (path.contains("/git/ref/heads/")) {
                return "{\"object\":{\"sha\":\"abc\"}}";
            }
            if (path.contains("/pulls?")) {
                return "[]";
            }
            if (path.endsWith("/pulls")) {
                return "{\"html_url\":\"https://github.com/davidparry/factory-springai/pull/9\"}";
            }
            if ("GET".equals(method) && path.contains("/contents/")) {
                return "{\"type\":\"file\",\"sha\":\"def\"}";
            }
            return "";
        };
    }

    private static String currentApplication() throws Exception {
        java.nio.file.Path start = java.nio.file.Path.of("").toAbsolutePath();
        while (start != null) {
            java.nio.file.Path file = start.resolve("factory-app/src/main/resources/application.yml");
            if (java.nio.file.Files.isRegularFile(file)) {
                return java.nio.file.Files.readString(file);
            }
            start = start.getParent();
        }
        throw new IllegalStateException("application.yml");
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
                return "{\"type\":\"file\",\"sha\":\"def\"}";
            }
            return "";
        };
    }

    private GitHubChangePublisher publisher(GitHubChangePublisher.GitHubClient client) {
        return new GitHubChangePublisher(true, "davidparry/factory-springai", "trunk", "factory-github-token",
                name -> "token", client, this.json);
    }

    private GitHubChangePublisher publisher(boolean enabled, String token, boolean existing) {
        return new GitHubChangePublisher(enabled, "davidparry/factory-springai", "trunk", "factory-github-token",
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
                    if ("GET".equals(method) && path.contains("/contents/")) {
                        return "{\"type\":\"file\",\"sha\":\"def\"}";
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
