package com.davidparry.factory.adapter.improvement;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.davidparry.factory.adapter.improvement.LocalChanges.Prepared;
import com.davidparry.factory.domain.improvement.FileEdit;

import static org.assertj.core.api.Assertions.assertThat;

/** A local improvement branch is ready while the checkout the person is using stays put. */
class LocalChangeBranchTest {

    @Test
    void aBranchIsCreatedWithoutTouchingTheCheckout(@TempDir Path repository) throws Exception {
        git(repository, "init", "-b", "main");
        Files.writeString(repository.resolve("README"), "start\n");
        git(repository, "add", "README");
        git(repository, "commit", "-m", "start");
        String head = gitOut(repository, "rev-parse", "HEAD");
        Files.writeString(repository.resolve("README"), "start\ndirty\n");

        Prepared prepared = new LocalChangeBranch(repository).prepare("billing", "readiness",
                List.of(new FileEdit("agents/readiness/system.md", "narrower\n")));

        assertThat(prepared.branch()).isEqualTo("improve/billing/readiness");
        assertThat(prepared.note()).isNull();
        assertThat(prepared.diff()).contains("narrower").doesNotContain("dirty");
        assertThat(gitOut(repository, "rev-parse", "HEAD")).isEqualTo(head);
        assertThat(gitOut(repository, "symbolic-ref", "HEAD")).isEqualTo("refs/heads/main");
        assertThat(gitOut(repository, "status", "--porcelain")).isEqualTo(" M README");
        assertThat(Files.readString(repository.resolve("README"))).isEqualTo("start\ndirty\n");
        assertThat(Files.exists(repository.resolve("agents/readiness/system.md"))).isFalse();
        assertThat(gitOut(repository, "show", prepared.branch() + ":agents/readiness/system.md")).contains("narrower");
    }

    @Test
    void aDirectoryThatIsNotARepositoryStillReturnsADiff(@TempDir Path directory) throws Exception {
        Prepared prepared = new LocalChangeBranch(directory).prepare("billing", "readiness",
                List.of(new FileEdit("agents/readiness/system.md", "narrower\n")));

        assertThat(prepared.branch()).isNull();
        assertThat(prepared.note()).isEqualTo(LocalChangeBranch.LOCAL_FAILED);
        assertThat(prepared.diff()).contains("narrower");
        assertThat(Files.exists(directory.resolve(".git"))).isFalse();
    }

    @Test
    void theRepositoryIsTheNearestFolderWithGitOrTheStartWhenThereIsNone(@TempDir Path directory) throws Exception {
        Path nested = Files.createDirectories(directory.resolve("agents/readiness"));

        assertThat(LocalChangeBranch.repository(nested)).isEqualTo(nested.toAbsolutePath().normalize());

        git(directory, "init", "-b", "main");

        assertThat(LocalChangeBranch.repository(nested)).isEqualTo(directory.toAbsolutePath().normalize());
    }

    @Test
    void anEditOutsideTheAllowlistIsNeitherBranchedNorPreviewed(@TempDir Path repository) {
        LocalChangeBranch local = new LocalChangeBranch(repository);
        List<FileEdit> workflow = List.of(new FileEdit(".github/workflows/ci.yml", "on: push\n"));

        assertThat(local.prepare("billing", "readiness", workflow)).isEqualTo(Prepared.none());
        assertThat(local.prepare("billing", "readiness", List.of())).isEqualTo(Prepared.none());
        assertThat(local.preview(workflow)).isNull();
        assertThat(local.preview(List.of())).isNull();
        assertThat(local.preview(null)).isNull();
    }

    @Test
    void theImproveBranchIsNotMovedWhileItIsCheckedOut(@TempDir Path repository) throws Exception {
        git(repository, "init", "-b", "main");
        Files.writeString(repository.resolve("README"), "start\n");
        git(repository, "add", "README");
        git(repository, "commit", "-m", "start");
        git(repository, "checkout", "-b", "improve/billing/readiness");
        String head = gitOut(repository, "rev-parse", "HEAD");

        Prepared prepared = new LocalChangeBranch(repository).prepare("billing", "readiness",
                List.of(new FileEdit("agents/readiness/system.md", "narrower\n")));

        assertThat(prepared.branch()).isNull();
        assertThat(prepared.note()).isEqualTo(LocalChangeBranch.LOCAL_FAILED + " improve/billing/readiness is checked out.");
        assertThat(prepared.diff()).contains("+narrower");
        assertThat(gitOut(repository, "rev-parse", "HEAD")).isEqualTo(head);
    }

    @Test
    void anEditToATrackedFileDiffsAgainstItAndAnUnchangedFileHasNoDiff(@TempDir Path repository) throws Exception {
        git(repository, "init", "-b", "main");
        Files.createDirectories(repository.resolve("agents/readiness"));
        Files.writeString(repository.resolve("agents/readiness/system.md"), "broad\n");
        git(repository, "add", "agents/readiness/system.md");
        git(repository, "commit", "-m", "start");
        LocalChangeBranch local = new LocalChangeBranch(repository);

        assertThat(local.preview(List.of(new FileEdit("agents/readiness/system.md", "narrower\n")))).isEqualTo("""
                diff --git a/agents/readiness/system.md b/agents/readiness/system.md
                --- a/agents/readiness/system.md
                +++ b/agents/readiness/system.md
                @@ -1,1 +1,1 @@
                -broad
                +narrower
                """);

        Prepared unchanged = local.prepare("billing", "readiness",
                List.of(new FileEdit("agents/readiness/system.md", "broad\n")));

        assertThat(unchanged.branch()).isEqualTo("improve/billing/readiness");
        assertThat(unchanged.diff()).isNull();
        assertThat(unchanged.note()).isNull();
    }

    @Test
    void aWorktreesGitFileMarksTheRepositoryToo(@TempDir Path directory) throws Exception {
        Files.writeString(directory.resolve(".git"), "gitdir: /elsewhere/.git/worktrees/factory\n");
        Path nested = Files.createDirectories(directory.resolve("agents/readiness"));

        assertThat(LocalChangeBranch.repository(nested)).isEqualTo(directory.toAbsolutePath().normalize());
    }

    @Test
    void anInterruptedOrStalledGitLeavesTheDiffAgainstTheTrackedFileAndNoBranch(@TempDir Path repository)
            throws Exception {
        tracked(repository, "broad\n");
        List<FileEdit> edit = List.of(new FileEdit("agents/readiness/system.md", "narrower\n"));

        Thread.currentThread().interrupt();
        Prepared interrupted = new LocalChangeBranch(repository).prepare("billing", "readiness", edit);
        assertThat(Thread.interrupted()).as("the interrupt is kept for the caller").isTrue();
        Prepared stalled = new LocalChangeBranch(repository, Duration.ofNanos(1)).prepare("billing", "readiness", edit);

        assertThat(List.of(interrupted, stalled)).allSatisfy(prepared -> {
            assertThat(prepared.branch()).isNull();
            assertThat(prepared.note()).isEqualTo(LocalChangeBranch.LOCAL_FAILED);
            assertThat(prepared.diff()).contains("-broad", "+narrower");
        });
        assertThat(gitOut(repository, "branch", "--list", "improve/*")).isEmpty();
    }

    @Test
    void aFileTooLargeOrNotUtf8IsPreviewedAsNew(@TempDir Path repository) throws Exception {
        Files.createDirectories(repository.resolve("agents/readiness"));
        Files.writeString(repository.resolve("agents/readiness/system.md"), "x".repeat(100_001));
        Files.write(repository.resolve("agents/readiness/user.md"), new byte[] {(byte) 0xC3, (byte) 0x28});

        assertThat(new LocalChangeBranch(repository).preview(List.of(
                new FileEdit("agents/readiness/system.md", "narrower\n"),
                new FileEdit("agents/readiness/user.md", "ask\n")))).isEqualTo("""
                diff --git a/agents/readiness/system.md b/agents/readiness/system.md
                new file mode 100644
                --- /dev/null
                +++ b/agents/readiness/system.md
                @@ -0,0 +1,1 @@
                +narrower
                diff --git a/agents/readiness/user.md b/agents/readiness/user.md
                new file mode 100644
                --- /dev/null
                +++ b/agents/readiness/user.md
                @@ -0,0 +1,1 @@
                +ask
                """);
    }

    @Test
    void emptyingATrackedFileCommitsAnEmptyBlobAndDiffsAwayItsLines(@TempDir Path repository) throws Exception {
        tracked(repository, "broad\n");
        LocalChangeBranch local = new LocalChangeBranch(repository);
        List<FileEdit> emptied = List.of(new FileEdit("agents/readiness/system.md", ""));

        assertThat(local.preview(emptied)).endsWith("@@ -1,1 +0,0 @@\n-broad\n");
        Prepared prepared = local.prepare("billing", "readiness", emptied);

        assertThat(prepared.branch()).isEqualTo("improve/billing/readiness");
        assertThat(prepared.diff()).contains("-broad");
        assertThat(gitOut(repository, "cat-file", "-s", prepared.branch() + ":agents/readiness/system.md"))
                .isEqualTo("0");
    }

    @Test
    void blankPreparedTextIsNoText() {
        assertThat(new Prepared(" ", "\n", " ")).isEqualTo(Prepared.none());
    }

    private static void tracked(Path repository, String content) throws Exception {
        git(repository, "init", "-b", "main");
        Files.createDirectories(repository.resolve("agents/readiness"));
        Files.writeString(repository.resolve("agents/readiness/system.md"), content);
        git(repository, "add", "agents/readiness/system.md");
        git(repository, "commit", "-m", "start");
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
}
