package com.davidparry.factory.adapter.improvement;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import tools.jackson.databind.json.JsonMapper;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.improvement.ChangeKind;
import com.davidparry.factory.domain.improvement.FileEdit;
import com.davidparry.factory.domain.improvement.ImprovementWorkflow;
import com.davidparry.factory.domain.improvement.Judgment;
import com.davidparry.factory.domain.improvement.PublishResult;
import com.davidparry.factory.domain.improvement.TurnDraft;
import com.davidparry.factory.domain.improvement.TurnKind;
import com.davidparry.factory.domain.improvement.Verdict;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.RunStatus;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** A finished pass is pending when the factory returns, and judged only when the worker runs. */
class ImprovementWorkerTest {

    private static final Instant NOON = Instant.parse("2026-11-23T12:00:00Z");

    private final InMemoryImprovementStore store = new InMemoryImprovementStore();

    private final JsonMapper json = JsonMapper.builder().build();

    @Test
    void aFinishedPassIsPendingUntilTheWorkerJudgesIt() {
        AtomicBoolean judged = new AtomicBoolean();
        ImprovementWorker worker = worker((pass, turns) -> {
            judged.set(true);
            return new ImprovementWorkflow.Decision(
                    Judgment.instruction("readiness", Verdict.PARTIAL, "ask one question"), true);
        }, (work, judgment) -> PublishResult.skipped(GitHubChangePublisher.GIT_OFF));
        UUID pass = finished("billing", RunStatus.COMPLETED);

        assertThat(judged).isFalse();
        assertThat(this.store.list().getFirst().state()).isEqualTo("PENDING");

        assertThat(worker.judgeOne(NOON)).isEqualTo(1);
        assertThat(judged).isTrue();
        assertThat(this.store.list().getFirst().state()).isEqualTo("JUDGED");
        assertThat(this.store.judgments(pass)).singleElement()
                .satisfies(judgment -> assertThat(judgment.suggestion()).isEqualTo("ask one question"));
    }

    @Test
    void aCodeJudgmentKeepsItsEditsWhenNoPullRequestIsOpened() {
        ImprovementWorker worker = worker((pass, turns) -> new ImprovementWorkflow.Decision(
                new Judgment("readiness", Verdict.MISSED, ChangeKind.CODE, "narrow the pack",
                        List.of(new FileEdit("factory-core/src/main/resources/prompts/readiness.jinja", "narrower")), null),
                true),
                (work, judgment) -> PublishResult.skipped(GitHubChangePublisher.GIT_OFF));
        UUID pass = finished("billing", RunStatus.COMPLETED);

        worker.judgeOne(NOON);

        assertThat(this.store.judgments(pass)).singleElement().satisfies(judgment -> {
            assertThat(judgment.changeKind()).isEqualTo(ChangeKind.CODE);
            assertThat(judgment.pullRequest()).isNull();
            assertThat(judgment.publishNote()).isEqualTo(GitHubChangePublisher.GIT_OFF);
            assertThat(judgment.edits()).singleElement()
                    .satisfies(edit -> assertThat(edit.path()).isEqualTo("factory-core/src/main/resources/prompts/readiness.jinja"));
        });
    }

    @Test
    void aSmokeFailureDraftsTheFailingAgentsPackAndDoesNotPublishReadiness() {
        var pass = failedDesignPass();
        List<Judgment> published = new ArrayList<>();
        ImprovementWorker worker = worker(scripted(List.of(
                triage("design.components", "pack", "invented requirement ids"),
                draft("factory-core/src/main/resources/prompts/readiness.jinja", "no"),
                review(true, "looks fine"),
                draft("factory-core/src/main/resources/prompts/design.components.jinja", "only real ids"),
                review(true, "the pack now refuses invented ids"))),
                (work, judgment) -> {
                    published.add(judgment);
                    return PublishResult.opened("https://github.com/davidparry/factory-springai/pull/9");
                });

        worker.judgeOne(NOON);

        assertThat(published).singleElement().satisfies(judgment -> assertThat(judgment.edits()).singleElement()
                .satisfies(edit -> assertThat(edit.path()).isEqualTo("factory-core/src/main/resources/prompts/design.components.jinja")));
        assertThat(this.store.judgments(pass)).singleElement().satisfies(judgment -> {
            assertThat(judgment.agent()).isEqualTo("design.components");
            assertThat(judgment.changeKind()).isEqualTo(ChangeKind.PACK);
            assertThat(judgment.pullRequest()).contains("/pull/9");
            assertThat(judgment.publishNote()).isNull();
            assertThat(judgment.edits()).extracting(FileEdit::path).containsExactly("factory-core/src/main/resources/prompts/design.components.jinja");
        });
    }

    @Test
    void anAcceptedPackEditWithGitDisabledStoresTheReason() {
        var pass = failedDesignPass();
        List<String> calls = new ArrayList<>();
        GitHubChangePublisher publisher = new GitHubChangePublisher(false, "davidparry/factory-springai", "main",
                "factory-github-token", name -> "token", (method, path, body, token) -> {
                    calls.add(method);
                    return "";
                }, this.json);
        ImprovementWorker worker = worker(scripted(List.of(
                triage("design.components", "pack", "invented requirement ids"),
                draft("factory-core/src/main/resources/prompts/design.components.jinja", "only real ids"),
                review(true, "the pack now refuses invented ids"))), publisher);

        worker.judgeOne(NOON);

        assertThat(calls).isEmpty();
        assertThat(this.store.judgments(pass)).singleElement().satisfies(judgment -> {
            assertThat(judgment.pullRequest()).isNull();
            assertThat(judgment.publishNote()).isEqualTo(GitHubChangePublisher.GIT_OFF);
            assertThat(judgment.edits()).extracting(FileEdit::path).containsExactly("factory-core/src/main/resources/prompts/design.components.jinja");
        });
    }

    @Test
    void aRejectedDraftDoesNotCallGitHub() {
        var pass = failedDesignPass();
        AtomicBoolean called = new AtomicBoolean();
        ImprovementWorker worker = worker(scripted(List.of(
                triage("design.components", "pack", "invented requirement ids"),
                draft("factory-core/src/main/resources/prompts/design.components.jinja", "still invents ids"),
                review(false, "does not refuse invented ids"),
                draft("factory-core/src/main/resources/prompts/design.components.jinja", "still invents ids"),
                review(false, "still wrong"))),
                (work, judgment) -> {
                    called.set(true);
                    return PublishResult.opened("https://github.com/davidparry/factory-springai/pull/9");
                });

        worker.judgeOne(NOON);

        assertThat(called).isFalse();
        assertThat(this.store.judgments(pass)).singleElement().satisfies(judgment -> {
            assertThat(judgment.changeKind()).isEqualTo(ChangeKind.INSTRUCTION);
            assertThat(judgment.publishNote()).isEqualTo(ImprovementWorker.REVIEW_REJECTED);
            assertThat(judgment.pullRequest()).isNull();
        });
    }

    @Test
    void aProviderOutageWithNoBadOutputPublishesNothing() {
        var pass = failedDesignPass();
        AtomicBoolean called = new AtomicBoolean();
        ImprovementWorker worker = worker(scripted(List.of(
                triage("design.components", "none", "the provider was unauthorized and returned no design"))),
                (work, judgment) -> {
            called.set(true);
            return PublishResult.opened("https://github.com/davidparry/factory-springai/pull/9");
        });

        worker.judgeOne(NOON);

        assertThat(called).isFalse();
        assertThat(this.store.judgments(pass)).singleElement().satisfies(judgment -> {
            assertThat(judgment.changeKind()).isEqualTo(ChangeKind.NONE);
            assertThat(judgment.publishNote()).isNull();
            assertThat(judgment.pullRequest()).isNull();
        });
    }

    @Test
    void anAcceptedEditIsBranchedLocallyWhenTheRemoteCannotTakeAPullRequest(@TempDir Path repository) throws Exception {
        git(repository, "init", "-b", "main");
        Files.writeString(repository.resolve("README"), "start\n");
        git(repository, "add", "README");
        git(repository, "commit", "-m", "start");
        String head = gitOut(repository, "rev-parse", "HEAD");
        Files.writeString(repository.resolve("README"), "start\ndirty\n");
        var pass = failedDesignPass();
        List<String> calls = new ArrayList<>();
        GitHubChangePublisher publisher = new GitHubChangePublisher(false, "davidparry/factory-springai", "main",
                "factory-github-token", name -> "token", (method, path, body, token) -> {
                    calls.add(method);
                    return "";
                }, this.json);
        ImprovementWorker worker = worker(scripted(List.of(
                triage("design.components", "pack", "invented requirement ids"),
                draft("factory-core/src/main/resources/prompts/design.components.jinja", "only real ids"),
                review(true, "the pack now refuses invented ids"))), publisher, new LocalChangeBranch(repository));

        worker.judgeOne(NOON);

        assertThat(calls).isEmpty();
        assertThat(gitOut(repository, "rev-parse", "HEAD")).isEqualTo(head);
        assertThat(gitOut(repository, "symbolic-ref", "HEAD")).isEqualTo("refs/heads/main");
        assertThat(Files.readString(repository.resolve("README"))).isEqualTo("start\ndirty\n");
        assertThat(Files.exists(repository.resolve("factory-core/src/main/resources/prompts/design.components.jinja"))).isFalse();
        assertThat(this.store.judgments(pass)).singleElement().satisfies(judgment -> {
            assertThat(judgment.pullRequest()).isNull();
            assertThat(judgment.publishNote()).isEqualTo(GitHubChangePublisher.GIT_OFF);
            assertThat(judgment.branch()).isEqualTo("improve/smoke-20261129194737/design-components");
            assertThat(judgment.diff()).contains("only real ids");
        });
    }

    @Test
    void aWorkflowThatFailsLeavesThePassToBeLeasedAgain() {
        var pass = failedDesignPass();
        IllegalStateException failure = new IllegalStateException("model down");
        ImprovementWorker worker = worker((leased, turns) -> {
            throw failure;
        }, (work, judgment) -> PublishResult.skipped(GitHubChangePublisher.GIT_OFF));

        assertThatThrownBy(() -> worker.judgeOne(NOON)).isSameAs(failure);
        assertThat(this.store.get(pass)).hasValueSatisfying(view -> assertThat(view.state()).isEqualTo("PENDING"));
        assertThat(this.store.lease(NOON, ImprovementWorker.LEASE)).isPresent();
    }

    @Test
    void aPassWithNoTurnsIsJudgedWithoutAskingTheWorkflow() {
        var pass = this.store.open(new WorkId("billing"), NOON);
        this.store.finish(pass, RunStatus.COMPLETED, "metrics");
        AtomicBoolean asked = new AtomicBoolean();
        ImprovementWorker worker = worker((leased, turns) -> {
            asked.set(true);
            return new ImprovementWorkflow.Decision(Judgment.instruction("readiness", Verdict.MET, "nothing"), true);
        }, (work, judgment) -> PublishResult.skipped(GitHubChangePublisher.GIT_OFF));

        assertThat(worker.judgeOne(NOON)).isEqualTo(1);
        assertThat(asked).isFalse();
        assertThat(this.store.judgments(pass)).isEmpty();
        assertThat(this.store.get(pass)).hasValueSatisfying(view -> assertThat(view.state()).isEqualTo("JUDGED"));
    }

    @Test
    void aPullRequestThatCannotBeOpenedLeavesTheJudgmentWithTheReason() {
        var pass = failedDesignPass();
        ImprovementWorker worker = worker(acceptedPackEdit(), (work, judgment) -> {
            throw new IllegalStateException("GitHub down");
        });

        worker.judgeOne(NOON);

        assertThat(this.store.judgments(pass)).singleElement().satisfies(judgment -> {
            assertThat(judgment.pullRequest()).isNull();
            assertThat(judgment.publishNote()).isEqualTo("the pull request was not opened: IllegalStateException");
        });
    }

    @Test
    void aRemoteNoteAndALocalNoteAreBothKept(@TempDir Path directory) {
        var pass = failedDesignPass();
        ImprovementWorker worker = worker(acceptedPackEdit(),
                (work, judgment) -> PublishResult.skipped(GitHubChangePublisher.GIT_OFF), new LocalChangeBranch(directory));

        worker.judgeOne(NOON);

        assertThat(this.store.judgments(pass)).singleElement().satisfies(judgment -> {
            assertThat(judgment.publishNote()).isEqualTo(GitHubChangePublisher.GIT_OFF + " " + LocalChangeBranch.LOCAL_FAILED);
            assertThat(judgment.branch()).isNull();
            assertThat(judgment.diff()).contains("only real ids");
        });
    }

    @Test
    void aDisabledWorkerStartsNoThread() {
        ImprovementWorker worker = new ImprovementWorker(this.store, (pass, turns) -> {
            throw new AssertionError("a disabled worker judges nothing");
        }, (work, judgment) -> PublishResult.skipped(GitHubChangePublisher.GIT_OFF), LocalChanges.none(),
                new ImprovementSignal(), Clock.fixed(NOON, ZoneOffset.UTC), Duration.ofDays(90), false);

        worker.start();

        assertThat(worker.isRunning()).isFalse();
        assertThat(worker.isAutoStartup()).isFalse();
        worker.stop();
    }

    private static ImprovementWorkflow acceptedPackEdit() {
        return (pass, turns) -> new ImprovementWorkflow.Decision(new Judgment("design.components", Verdict.MISSED,
                ChangeKind.PACK, "name only real ids",
                List.of(new FileEdit("factory-core/src/main/resources/prompts/design.components.jinja", "only real ids")), null), true);
    }

    private static void git(Path repository, String... args) throws Exception {
        List<String> command = new ArrayList<>();
        command.add("git");
        command.addAll(List.of(args));
        ProcessBuilder builder = new ProcessBuilder(command);
        builder.directory(repository.toFile());
        builder.environment().put("GIT_AUTHOR_NAME", "factory");
        builder.environment().put("GIT_AUTHOR_EMAIL", "factory@localhost");
        builder.environment().put("GIT_COMMITTER_NAME", "factory");
        builder.environment().put("GIT_COMMITTER_EMAIL", "factory@localhost");
        builder.redirectOutput(ProcessBuilder.Redirect.DISCARD);
        builder.redirectError(ProcessBuilder.Redirect.DISCARD);
        assertThat(builder.start().waitFor()).isZero();
    }

    private static String gitOut(Path repository, String... args) throws Exception {
        List<String> command = new ArrayList<>();
        command.add("git");
        command.addAll(List.of(args));
        ProcessBuilder builder = new ProcessBuilder(command);
        builder.directory(repository.toFile());
        builder.redirectError(ProcessBuilder.Redirect.DISCARD);
        Process process = builder.start();
        String out = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        assertThat(process.waitFor()).isZero();
        return out.stripTrailing();
    }

    private ImprovementWorkflow scripted(List<String> replies) {
        List<String> pending = new ArrayList<>(replies);
        ImprovementSteps steps = new ImprovementSteps(this.store);
        ImprovementSteps.Model model = new ImprovementSteps.Model() {

            @Override
            public <T> T ask(AgentId agent, Class<T> type, String message) {
                assertThat(pending).as("reply for " + agent).isNotEmpty();
                return ImprovementWorkerTest.this.json.readValue(pending.removeFirst(), type);
            }
        };
        return (pass, turns) -> steps.judge(new ImprovementCase(pass.id().toString(),
                AgentImprovementWorkflow.transcript(turns, pass.metrics()), AgentImprovementWorkflow.fallback(turns)),
                model, ImprovementSteps.DraftLoop.upTo(ImprovementAgent.DRAFTS));
    }

    private UUID finished(String work, RunStatus status) {
        UUID pass = this.store.open(new WorkId(work), NOON);
        this.store.append(pass, new TurnDraft("readiness", 1, null, "qwen3:8b", TurnKind.MODEL,
                "prompt:\nthe requirements\nreply:\nready"));
        this.store.finish(pass, status, "tokens=1");
        return pass;
    }

    private UUID failedDesignPass() {
        var pass = this.store.open(new WorkId("smoke-20261129194737"), NOON);
        this.store.append(pass, new TurnDraft(null, null, null, null, TurnKind.SCREEN,
                "outcome: allowed\ntext:\nInvoices are issued in EUR and kept for 90 days."));
        this.store.append(pass, new TurnDraft("readiness", 1, null, "qwen3:8b-q4_K_M", TurnKind.MODEL,
                "reply:\n{\"status\":\"READY\"}"));
        this.store.append(pass, new TurnDraft("design.components", 1, null, "claude-sonnet-5-5", TurnKind.MODEL,
                "reply:\nfailed: UnauthorizedException"));
        this.store.append(pass, new TurnDraft("design.components", 1, null, "qwen", TurnKind.MODEL,
                "reply:\n{\"requirementIds\":[\"REQ-001\"]}"));
        this.store.append(pass, new TurnDraft("design.components", 2, null, "qwen", TurnKind.MODEL,
                "Previous attempt was rejected (REQ-001 is not in the requirements)\nreply:\n{\"requirementIds\":[\"REQ-002\"]}"));
        this.store.finish(pass, RunStatus.FAILED, "status: failed\nreason: schema-invalid\nsteps: 2\n");
        return pass;
    }

    private static String triage(String agent, String kind, String suggestion) {
        return "{\"agent\":\"" + agent + "\",\"verdict\":\"missed\",\"changeKind\":\"" + kind + "\",\"suggestion\":\""
                + suggestion + "\"}";
    }

    private static String draft(String path, String content) {
        return "{\"suggestion\":\"draft\",\"files\":[{\"path\":\"" + path + "\",\"content\":\"" + content + "\"}]}";
    }

    private static String review(boolean accepted, String suggestion) {
        return "{\"accepted\":" + accepted + ",\"suggestion\":\"" + suggestion + "\"}";
    }

    private ImprovementWorker worker(ImprovementWorkflow workflow, ImprovementWorker.ChangePublisher publisher) {
        return worker(workflow, publisher, LocalChanges.none());
    }

    private ImprovementWorker worker(ImprovementWorkflow workflow, ImprovementWorker.ChangePublisher publisher,
            LocalChanges local) {
        return new ImprovementWorker(this.store, workflow, publisher, local, new ImprovementSignal(),
                Clock.fixed(NOON, ZoneOffset.UTC), Duration.ofDays(90));
    }
}
