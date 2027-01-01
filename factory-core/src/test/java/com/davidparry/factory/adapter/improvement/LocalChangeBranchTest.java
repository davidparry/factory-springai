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

    private static final String DIRECTORY = "factory-core/src/main/resources/agents/design-components";

    private static final String PACK = DIRECTORY + "/system.md";

    @Test
    void aBranchIsCreatedWithoutTouchingTheCheckout(@TempDir Path repository) throws Exception {
        tracked(repository, "broad\n");
        Files.writeString(repository.resolve("README"), "start\n");
        git(repository, "add", "README");
        git(repository, "commit", "-m", "start");
        String head = gitOut(repository, "rev-parse", "HEAD");
        Files.writeString(repository.resolve("README"), "start\ndirty\n");

        Prepared prepared = new LocalChangeBranch(repository).prepare("billing", "design.components",
                List.of(new FileEdit(PACK, "narrower\n")));

        assertThat(prepared.branch()).isEqualTo("improve/billing/design-components");
        assertThat(prepared.note()).isNull();
        assertThat(prepared.diff()).contains("narrower").doesNotContain("dirty");
        assertThat(gitOut(repository, "rev-parse", "HEAD")).isEqualTo(head);
        assertThat(gitOut(repository, "symbolic-ref", "HEAD")).isEqualTo("refs/heads/main");
        assertThat(gitOut(repository, "status", "--porcelain")).isEqualTo(" M README");
        assertThat(Files.readString(repository.resolve("README"))).isEqualTo("start\ndirty\n");
        assertThat(Files.readString(repository.resolve(PACK))).isEqualTo("broad\n");
        assertThat(gitOut(repository, "show", prepared.branch() + ":" + PACK)).contains("narrower");
    }

    @Test
    void aPackFileThatIsNotTrackedInTheLocalBaseCannotCreateABranch(@TempDir Path repository) throws Exception {
        git(repository, "init", "-b", "main");
        git(repository, "commit", "--allow-empty", "-m", "start");
        Files.createDirectories(repository.resolve(DIRECTORY));
        Files.writeString(repository.resolve(PACK), "untracked\n");

        Prepared prepared = new LocalChangeBranch(repository).prepare("billing", "design.components",
                List.of(new FileEdit(PACK, "narrower\n")));

        assertThat(prepared.branch()).isNull();
        assertThat(prepared.note()).contains("missing from the local base commit");
        assertThat(gitOut(repository, "branch", "--list", "improve/*")).isEmpty();
    }

    @Test
    void aDirectoryThatIsNotARepositoryStillReturnsADiff(@TempDir Path directory) throws Exception {
        Prepared prepared = new LocalChangeBranch(directory).prepare("billing", "design.components",
                List.of(new FileEdit(PACK, "narrower\n")));

        assertThat(prepared.branch()).isNull();
        assertThat(prepared.note()).isEqualTo(LocalChangeBranch.LOCAL_FAILED);
        assertThat(prepared.diff()).contains("narrower");
        assertThat(Files.exists(directory.resolve(".git"))).isFalse();
    }

    @Test
    void theRepositoryIsTheNearestFolderWithGitOrTheStartWhenThereIsNone(@TempDir Path directory) throws Exception {
        Path nested = Files.createDirectories(directory.resolve("agents/design-components"));

        assertThat(LocalChangeBranch.repository(nested)).isEqualTo(nested.toAbsolutePath().normalize());

        git(directory, "init", "-b", "main");

        assertThat(LocalChangeBranch.repository(nested)).isEqualTo(directory.toAbsolutePath().normalize());
    }

    @Test
    void anEditOutsideTheAllowlistIsNeitherBranchedNorPreviewed(@TempDir Path repository) {
        LocalChangeBranch local = new LocalChangeBranch(repository);
        List<FileEdit> workflow = List.of(new FileEdit(".github/workflows/ci.yml", "on: push\n"));

        assertThat(local.prepare("billing", "design.components", workflow)).isEqualTo(Prepared.none());
        assertThat(local.prepare("billing", "design.components", List.of())).isEqualTo(Prepared.none());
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
        git(repository, "checkout", "-b", "improve/billing/design-components");
        String head = gitOut(repository, "rev-parse", "HEAD");

        Prepared prepared = new LocalChangeBranch(repository).prepare("billing", "design.components",
                List.of(new FileEdit(PACK, "narrower\n")));

        assertThat(prepared.branch()).isNull();
        assertThat(prepared.note()).isEqualTo(LocalChangeBranch.LOCAL_FAILED + " improve/billing/design-components is checked out.");
        assertThat(prepared.diff()).contains("+narrower");
        assertThat(gitOut(repository, "rev-parse", "HEAD")).isEqualTo(head);
    }

    @Test
    void anEditToATrackedFileDiffsAgainstItAndAnUnchangedFileHasNoDiff(@TempDir Path repository) throws Exception {
        tracked(repository, "broad\n");
        LocalChangeBranch local = new LocalChangeBranch(repository);

        assertThat(local.preview(List.of(new FileEdit(PACK, "narrower\n")))).isEqualTo("""
                diff --git a/%s b/%s
                --- a/%s
                +++ b/%s
                @@ -1,1 +1,1 @@
                -broad
                +narrower
                """.formatted(PACK, PACK, PACK, PACK));

        Prepared unchanged = local.prepare("billing", "design.components",
                List.of(new FileEdit(PACK, "broad\n")));

        assertThat(unchanged.branch()).isEqualTo("improve/billing/design-components");
        assertThat(unchanged.diff()).isNull();
        assertThat(unchanged.note()).isNull();
    }

    @Test
    void aWorktreesGitFileMarksTheRepositoryToo(@TempDir Path directory) throws Exception {
        Files.writeString(directory.resolve(".git"), "gitdir: /elsewhere/.git/worktrees/factory\n");
        Path nested = Files.createDirectories(directory.resolve("agents/design-components"));

        assertThat(LocalChangeBranch.repository(nested)).isEqualTo(directory.toAbsolutePath().normalize());
    }

    @Test
    void anInterruptedOrStalledGitLeavesTheDiffAgainstTheTrackedFileAndNoBranch(@TempDir Path repository)
            throws Exception {
        tracked(repository, "broad\n");
        List<FileEdit> edit = List.of(new FileEdit(PACK, "narrower\n"));

        Thread.currentThread().interrupt();
        Prepared interrupted = new LocalChangeBranch(repository).prepare("billing", "design.components", edit);
        assertThat(Thread.interrupted()).as("the interrupt is kept for the caller").isTrue();
        Prepared stalled = new LocalChangeBranch(repository, Duration.ofNanos(1)).prepare("billing", "design.components", edit);

        assertThat(List.of(interrupted, stalled)).allSatisfy(prepared -> {
            assertThat(prepared.branch()).isNull();
            assertThat(prepared.note()).isEqualTo(LocalChangeBranch.LOCAL_FAILED);
            assertThat(prepared.diff()).contains("-broad", "+narrower");
        });
        assertThat(gitOut(repository, "branch", "--list", "improve/*")).isEmpty();
    }

    @Test
    void aFileTooLargeOrNotUtf8IsPreviewedAsNew(@TempDir Path repository) throws Exception {
        Files.createDirectories(repository.resolve(DIRECTORY + "/skills"));
        Files.writeString(repository.resolve(PACK), "x".repeat(100_001));
        String skill = DIRECTORY + "/skills/ambiguity-default.md";
        Files.write(repository.resolve(skill), new byte[] {(byte) 0xC3, (byte) 0x28});

        assertThat(new LocalChangeBranch(repository).preview(List.of(
                new FileEdit(PACK, "narrower\n"),
                new FileEdit(skill, "ask\n")))).isEqualTo("""
                diff --git a/%s b/%s
                new file mode 100644
                --- /dev/null
                +++ b/%s
                @@ -0,0 +1,1 @@
                +narrower
                diff --git a/%s b/%s
                new file mode 100644
                --- /dev/null
                +++ b/%s
                @@ -0,0 +1,1 @@
                +ask
                """.formatted(PACK, PACK, PACK, skill, skill, skill));
    }

    @Test
    void emptyingATrackedFileCommitsAnEmptyBlobAndDiffsAwayItsLines(@TempDir Path repository) throws Exception {
        tracked(repository, "broad\n");
        LocalChangeBranch local = new LocalChangeBranch(repository);
        List<FileEdit> emptied = List.of(new FileEdit(PACK, ""));

        assertThat(local.preview(emptied)).endsWith("@@ -1,1 +0,0 @@\n-broad\n");
        Prepared prepared = local.prepare("billing", "design.components", emptied);

        assertThat(prepared.branch()).isEqualTo("improve/billing/design-components");
        assertThat(prepared.diff()).contains("-broad");
        assertThat(gitOut(repository, "cat-file", "-s", prepared.branch() + ":" + PACK))
                .isEqualTo("0");
    }

    @Test
    void aConfigurationEditThatChangesAProtectedKeyIsNeitherBranchedNorPreviewed(@TempDir Path repository)
            throws Exception {
        String current = currentApplication();
        String kept = current.replace("max-per-file: 20", "max-per-file: 21");
        List<FileEdit> allowed = List.of(new FileEdit("factory-app/src/main/resources/application.yml", kept));
        List<FileEdit> refused = List.of(new FileEdit("factory-app/src/main/resources/application.yml", "factory: {}\n"));
        LocalChangeBranch local = new LocalChangeBranch(repository);

        assertThat(local.preview(refused)).isNull();
        assertThat(local.prepare("billing", "design.components", refused)).isEqualTo(Prepared.none());
        assertThat(local.preview(allowed)).contains("max-per-file");
    }

    @Test
    void aPackThatBelongsToAnotherAgentAndACodeEditAreHandled(@TempDir Path repository) throws Exception {
        tracked(repository, "broad\n");
        String other = "factory-core/src/main/resources/agents/design.risks/system.md";
        Files.createDirectories(repository.resolve(other).getParent());
        Files.writeString(repository.resolve(other), "risks\n");
        git(repository, "add", other);
        git(repository, "commit", "-m", "risks");
        String code = "factory-core/src/main/java/com/davidparry/factory/Gate.java";
        Files.createDirectories(repository.resolve(code).getParent());
        Files.writeString(repository.resolve(code), "package com.davidparry.factory; class Gate {}\n");
        git(repository, "add", code);
        git(repository, "commit", "-m", "code");
        LocalChangeBranch local = new LocalChangeBranch(repository);

        assertThat(local.prepare("billing", "design.components", List.of(new FileEdit(other, "narrower\n"))))
                .isEqualTo(Prepared.none());
        Prepared prepared = local.prepare("billing", "design.components",
                List.of(new FileEdit(code, "package com.davidparry.factory; class Gate { }\n")));
        assertThat(prepared.branch()).isEqualTo("improve/billing/design-components");
        assertThat(prepared.diff()).contains("Gate");
    }

    @Test
    void aPreviewDoesNotFollowALinkOutOfTheRepository(@TempDir Path repository, @TempDir Path outside)
            throws Exception {
        tracked(repository, "broad\n");
        Path escaped = outside.resolve(PACK);
        Files.createDirectories(escaped.getParent());
        Files.writeString(escaped, "secret\n");
        delete(repository.resolve("factory-core"));
        Files.createSymbolicLink(repository.resolve("factory-core"), outside.resolve("factory-core"));

        assertThat(new LocalChangeBranch(repository).preview(List.of(new FileEdit(PACK, "narrower\n"))))
                .contains("new file mode 100644");
    }

    @Test
    void blankPreparedTextIsNoText() {
        assertThat(new Prepared(" ", "\n", " ")).isEqualTo(Prepared.none());
    }

    private static String currentApplication() throws Exception {
        Path start = Path.of("").toAbsolutePath();
        while (start != null) {
            Path file = start.resolve("factory-app/src/main/resources/application.yml");
            if (Files.isRegularFile(file)) {
                return Files.readString(file);
            }
            start = start.getParent();
        }
        throw new IllegalStateException("application.yml");
    }

    private static void tracked(Path repository, String content) throws Exception {
        git(repository, "init", "-b", "main");
        Files.createDirectories(repository.resolve(DIRECTORY));
        Files.writeString(repository.resolve(PACK), content);
        git(repository, "add", PACK);
        git(repository, "commit", "-m", "start");
    }

    private static void delete(Path root) throws Exception {
        try (var walk = Files.walk(root)) {
            walk.sorted(java.util.Comparator.reverseOrder()).forEach(path -> {
                try {
                    Files.deleteIfExists(path);
                }
                catch (java.io.IOException ex) {
                    throw new IllegalStateException(path.toString(), ex);
                }
            });
        }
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
