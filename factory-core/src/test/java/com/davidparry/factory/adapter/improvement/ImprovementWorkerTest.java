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
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.core.io.DefaultResourceLoader;

import tools.jackson.databind.json.JsonMapper;

import com.davidparry.factory.adapter.agent.ClasspathAgentPackLoader;
import com.davidparry.factory.adapter.graph.GraphImprovementWorkflow;
import com.davidparry.factory.domain.improvement.ChangeKind;
import com.davidparry.factory.domain.improvement.FileEdit;
import com.davidparry.factory.domain.improvement.ImprovementStore;
import com.davidparry.factory.domain.improvement.ImprovementWorkflow;
import com.davidparry.factory.domain.improvement.Judgment;
import com.davidparry.factory.domain.improvement.PublishResult;
import com.davidparry.factory.domain.improvement.TurnDraft;
import com.davidparry.factory.domain.improvement.TurnKind;
import com.davidparry.factory.domain.improvement.Verdict;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.RunResult;
import com.davidparry.factory.domain.run.RunState;
import com.davidparry.factory.domain.run.RunStatus;
import com.davidparry.factory.testsupport.ImprovementModels;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** A finished pass is pending when the factory returns, and judged only when the worker runs. */
class ImprovementWorkerTest {

    private static final Instant NOON = Instant.parse("2026-11-23T12:00:00Z");

    private static final String DESIGN_PACK = "factory-core/src/main/resources/agents/design-components/system.md";

    private static final String FACTORY_CODE = "factory-core/src/main/java/com/davidparry/factory/Example.java";

    private final InMemoryImprovementStore store = new InMemoryImprovementStore();

    private final JsonMapper json = JsonMapper.builder().build();

    private final ClasspathAgentPackLoader packs = new ClasspathAgentPackLoader(new DefaultResourceLoader());

    @AfterEach
    void reset() {
        Replay.close();
        Replay.use(ImprovementStore.none());
    }

    @ParameterizedTest
    @EnumSource(value = RunStatus.class, names = { "FAILED", "ESCALATED", "TERMINATED", "WAITING", "COMPLETED" })
    void aStoppedPassIsPending(RunStatus status) {
        Replay.use(this.store);
        ImprovementRunObserver observer = new ImprovementRunObserver(this.store, new ImprovementSignal(), null);

        RunResult result = observer.observeRun(new WorkId("billing"), () -> {
            Replay.nest("readiness");
            Replay.pack("judge the requirements");
            Replay.model("decision", "the requirements", "ready");
            Replay.unnest(true);
            return result(status);
        });

        assertThat(result.status()).isEqualTo(status);
        assertThat(this.store.list()).singleElement().satisfies(pass -> {
            assertThat(pass.state()).isEqualTo("PENDING");
            assertThat(pass.status()).isEqualTo(status);
        });
    }

    @Test
    void finishReturnsBeforeThePassIsJudged() {
        Replay.use(this.store);
        AtomicBoolean judged = new AtomicBoolean();
        ImprovementWorker worker = worker((pass, turns) -> {
            judged.set(true);
            return new ImprovementWorkflow.Decision(
                    Judgment.instruction("readiness", Verdict.PARTIAL, "ask one question"), true);
        }, (work, judgment) -> PublishResult.skipped(GitHubChangePublisher.GIT_OFF));
        ImprovementRunObserver observer = new ImprovementRunObserver(this.store, new ImprovementSignal(), null);

        observer.observeRun(new WorkId("billing"), () -> {
            Replay.nest("readiness");
            Replay.pack("judge the requirements");
            Replay.model("decision", "the requirements", "ready");
            Replay.unnest(true);
            return result(RunStatus.COMPLETED);
        });

        assertThat(judged).isFalse();
        assertThat(this.store.list().getFirst().state()).isEqualTo("PENDING");

        assertThat(worker.judgeOne(NOON)).isEqualTo(1);
        assertThat(judged).isTrue();
        assertThat(this.store.list().getFirst().state()).isEqualTo("JUDGED");
        assertThat(this.store.judgments(this.store.list().getFirst().id())).singleElement()
                .satisfies(judgment -> assertThat(judgment.suggestion()).isEqualTo("ask one question"));
    }

    @Test
    void aFailedWakeLeavesThePassToBePolled() {
        Replay.use(this.store);
        ImprovementSignal signal = new ImprovementSignal() {
            @Override
            public void wake() {
                throw new IllegalStateException("broker down");
            }
        };
        new ImprovementRunObserver(this.store, signal, null).observeRun(new WorkId("billing"), () -> {
            Replay.nest("readiness");
            Replay.model("decision", "prompt", "reply");
            Replay.unnest(true);
            return result(RunStatus.FAILED);
        });

        assertThat(this.store.lease(NOON, Duration.ofMinutes(1))).isPresent();
    }

    @Test
    void aCodeJudgmentKeepsItsEditsWhenNoPullRequestIsOpened() {
        Replay.use(this.store);
        ImprovementWorker worker = worker((pass, turns) -> new ImprovementWorkflow.Decision(
                new Judgment("readiness", Verdict.MISSED, ChangeKind.CODE, "narrow the pack",
                        List.of(new FileEdit(FACTORY_CODE, "package com.davidparry.factory; class Example {}")), null),
                true),
                (work, judgment) -> PublishResult.skipped(GitHubChangePublisher.GIT_OFF));
        var pass = this.store.open(new WorkId("billing"), NOON);
        Replay.open(pass);
        Replay.nest("readiness");
        Replay.pack("the pack");
        Replay.model("decision", "prompt", "reply");
        Replay.unnest(true);
        Replay.close();
        this.store.finish(pass, RunStatus.COMPLETED, "tokens=1");

        worker.judgeOne(NOON);

        assertThat(this.store.judgments(pass)).singleElement().satisfies(judgment -> {
            assertThat(judgment.changeKind()).isEqualTo(ChangeKind.CODE);
            assertThat(judgment.pullRequest()).isNull();
            assertThat(judgment.publishNote()).isEqualTo(GitHubChangePublisher.GIT_OFF);
            assertThat(judgment.edits()).singleElement()
                    .satisfies(edit -> assertThat(edit.path()).isEqualTo(FACTORY_CODE));
        });
    }

    @Test
    void aSmokeFailureDraftsTheFailingAgentsPackAndDoesNotPublishReadiness() {
        var pass = failedDesignPass();
        List<Judgment> published = new ArrayList<>();
        ImprovementWorker worker = worker(scripted(List.of(
                triage("design.components", "pack", "invented requirement ids"),
                draft("factory-core/src/main/resources/agents/readiness/system.md", "no"),
                review(true, "looks fine"),
                draft(DESIGN_PACK, "only real ids"),
                review(true, "the pack now refuses invented ids"))),
                (work, judgment) -> {
                    published.add(judgment);
                    return PublishResult.opened("https://github.com/davidparry/factory-springai/pull/9");
                });

        worker.judgeOne(NOON);

        assertThat(published).singleElement().satisfies(judgment -> assertThat(judgment.edits()).singleElement()
                .satisfies(edit -> assertThat(edit.path()).isEqualTo(DESIGN_PACK)));
        assertThat(this.store.judgments(pass)).singleElement().satisfies(judgment -> {
            assertThat(judgment.agent()).isEqualTo("design.components");
            assertThat(judgment.changeKind()).isEqualTo(ChangeKind.PACK);
            assertThat(judgment.pullRequest()).contains("/pull/9");
            assertThat(judgment.publishNote()).isNull();
            assertThat(judgment.edits()).extracting(FileEdit::path).containsExactly(DESIGN_PACK);
        });
    }

    @Test
    void anAcceptedPackEditWithGitDisabledStoresTheReason() {
        var pass = failedDesignPass();
        List<String> calls = new ArrayList<>();
        GitHubChangePublisher publisher = new GitHubChangePublisher(false, "davidparry/factory-springai", "trunk",
                "factory-github-token", name -> "token", (method, path, body, token) -> {
                    calls.add(method);
                    return "";
                }, this.json);
        ImprovementWorker worker = worker(scripted(List.of(
                triage("design.components", "pack", "invented requirement ids"),
                draft(DESIGN_PACK, "only real ids"),
                review(true, "the pack now refuses invented ids"))), publisher);

        worker.judgeOne(NOON);

        assertThat(calls).isEmpty();
        assertThat(this.store.judgments(pass)).singleElement().satisfies(judgment -> {
            assertThat(judgment.pullRequest()).isNull();
            assertThat(judgment.publishNote()).isEqualTo(GitHubChangePublisher.GIT_OFF);
            assertThat(judgment.edits()).extracting(FileEdit::path).containsExactly(DESIGN_PACK);
        });
    }

    @Test
    void aRejectedDraftDoesNotCallGitHub() {
        var pass = failedDesignPass();
        AtomicBoolean called = new AtomicBoolean();
        ImprovementWorker worker = worker(scripted(List.of(
                triage("design.components", "pack", "invented requirement ids"),
                draft(DESIGN_PACK, "still invents ids"),
                review(false, "does not refuse invented ids"),
                draft(DESIGN_PACK, "still invents ids"),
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

    @ParameterizedTest
    @CsvSource({
            "pack, agents/design-components/system.md, product instructions",
            "pack, factory-core/src/main/resources/agents/design-components/skills/new.md, product instructions",
            "pack, factory-core/src/main/resources/agents/readiness/system.md, wrong pack",
            "pack, factory-core/src/main/resources/agents/design-components/system.md, public class PetCatalog {}",
            "code, factory-core/src/main/java/com/example/petstore/Pet.java, package com.example.petstore; class Pet {}",
            "code, factory-core/src/main/java/com/davidparry/factory/Pet.java, package com.example.petstore; class Pet {}",
            "code, factory-core/src/main/java/com/davidparry/factory/domain/run/HumanGate.java, package com.davidparry.factory.domain.run; class HumanGate {}"
    })
    void aSupposedlyAcceptedOutOfScopeChangeDoesNotReachTheLocalOrRemotePublisher(String kind, String path,
            String content) {
        var pass = failedDesignPass();
        var local = mock(LocalChanges.class);
        var publisher = mock(ImprovementWorker.ChangePublisher.class);
        var edit = new FileEdit(path, content);
        ImprovementWorker worker = worker((leased, turns) -> new ImprovementWorkflow.Decision(
                new Judgment("design.components", Verdict.MISSED, ChangeKind.parse(kind), "the proposal",
                        List.of(edit), null), true), publisher, local);

        assertThat(worker.judgeOne(NOON)).isEqualTo(1);

        verifyNoInteractions(local, publisher);
        assertThat(this.store.judgments(pass)).singleElement().satisfies(judgment -> {
            assertThat(judgment.changeKind()).isEqualTo(ChangeKind.INSTRUCTION);
            assertThat(judgment.publishNote()).isEqualTo(ImprovementWorker.CHANGE_REFUSED);
            assertThat(judgment.edits()).containsExactly(edit);
            assertThat(judgment.branch()).isNull();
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
        git(repository, "init", "-b", "trunk");
        Files.writeString(repository.resolve("README"), "start\n");
        Path pack = repository.resolve(DESIGN_PACK);
        Files.createDirectories(pack.getParent());
        Files.writeString(pack, "original design prompt\n");
        git(repository, "add", "README", DESIGN_PACK);
        git(repository, "commit", "-m", "start");
        String head = gitOut(repository, "rev-parse", "HEAD");
        Files.writeString(repository.resolve("README"), "start\ndirty\n");
        var pass = failedDesignPass();
        List<String> calls = new ArrayList<>();
        GitHubChangePublisher publisher = new GitHubChangePublisher(false, "davidparry/factory-springai", "trunk",
                "factory-github-token", name -> "token", (method, path, body, token) -> {
                    calls.add(method);
                    return "";
                }, this.json);
        ImprovementWorker worker = worker(scripted(List.of(
                triage("design.components", "pack", "invented requirement ids"),
                draft(DESIGN_PACK, "only real ids"),
                review(true, "the pack now refuses invented ids"))), publisher, new LocalChangeBranch(repository));

        worker.judgeOne(NOON);

        assertThat(calls).isEmpty();
        assertThat(gitOut(repository, "rev-parse", "HEAD")).isEqualTo(head);
        assertThat(gitOut(repository, "symbolic-ref", "HEAD")).isEqualTo("refs/heads/trunk");
        assertThat(Files.readString(repository.resolve("README"))).isEqualTo("start\ndirty\n");
        assertThat(Files.readString(pack)).isEqualTo("original design prompt\n");
        assertThat(this.store.judgments(pass)).singleElement().satisfies(judgment -> {
            assertThat(judgment.pullRequest()).isNull();
            assertThat(judgment.publishNote()).isEqualTo(GitHubChangePublisher.GIT_OFF);
            assertThat(judgment.branch()).isEqualTo("improve/smoke-20261129194737/design-components");
            assertThat(judgment.diff()).contains("only real ids");
        });
    }

    @Test
    void anAcceptedInstructionWithEditsKeepsAPreview() {
        var pass = failedDesignPass();
        var local = mock(LocalChanges.class);
        when(local.preview(org.mockito.ArgumentMatchers.any())).thenReturn("preview");
        var edit = new FileEdit("notes.md", "follow this");
        ImprovementWorker worker = worker((leased, turns) -> new ImprovementWorkflow.Decision(
                new Judgment("design.components", Verdict.PARTIAL, ChangeKind.INSTRUCTION, "read the note",
                        List.of(edit), null), true), mock(ImprovementWorker.ChangePublisher.class), local);

        assertThat(worker.judgeOne(NOON)).isEqualTo(1);
        assertThat(this.store.judgments(pass)).singleElement().extracting(Judgment::diff).isEqualTo("preview");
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
    void aRunningWorkerPollsAgainAfterAFailureAndJudgesThePass() throws Exception {
        var pass = failedDesignPass();
        AtomicInteger asked = new AtomicInteger();
        ImprovementSignal signal = new ImprovementSignal();
        ImprovementWorker worker = new ImprovementWorker(this.store, (leased, turns) -> {
            if (asked.incrementAndGet() == 1) {
                throw new IllegalStateException("model down");
            }
            return new ImprovementWorkflow.Decision(
                    Judgment.instruction("readiness", Verdict.PARTIAL, "ask one question"), true);
        }, (work, judgment) -> PublishResult.skipped(GitHubChangePublisher.GIT_OFF), LocalChanges.none(), signal,
                Clock.fixed(NOON, ZoneOffset.UTC), Duration.ofDays(90));

        worker.start();
        try {
            assertThat(worker.isRunning()).isTrue();
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
            while (!this.store.get(pass).map(view -> "JUDGED".equals(view.state())).orElse(false)) {
                assertThat(System.nanoTime()).as("the pass was never judged").isLessThan(deadline);
                signal.wake();
                Thread.sleep(5);
            }
        }
        finally {
            worker.stop();
        }

        assertThat(asked).hasValue(2);
        assertThat(this.store.judgments(pass)).extracting(Judgment::suggestion).containsExactly("ask one question");
    }

    @Test
    void aWorkerStoppedMidPassLeavesItToBeLeasedAgain() throws Exception {
        var pass = failedDesignPass();
        CountDownLatch judging = new CountDownLatch(1);
        ImprovementWorker worker = worker((leased, turns) -> {
            judging.countDown();
            try {
                new CountDownLatch(1).await();
            }
            catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
            }
            throw new IllegalStateException("stopped while judging");
        }, (work, judgment) -> PublishResult.skipped(GitHubChangePublisher.GIT_OFF));

        worker.start();
        assertThat(judging.await(5, TimeUnit.SECONDS)).isTrue();
        worker.stop();

        assertThat(worker.isRunning()).isFalse();
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (this.store.lease(NOON, ImprovementWorker.LEASE).isEmpty()) {
            assertThat(System.nanoTime()).as("the pass was never released").isLessThan(deadline);
            Thread.sleep(5);
        }
        assertThat(this.store.get(pass)).hasValueSatisfying(view -> assertThat(view.state()).isEqualTo("PENDING"));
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
                List.of(new FileEdit(DESIGN_PACK, "only real ids")), null), true);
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
        return new GraphImprovementWorkflow(this.packs, this.store, new ImprovementModels((agent, system, user) -> {
            assertThat(pending).as("reply for " + agent).isNotEmpty();
            return pending.removeFirst();
        }));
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

    private static RunResult result(RunStatus status) {
        return new RunResult(new RunState(status, null, null, List.of(), 0L, 0L, 0L, 1), 1);
    }
}
