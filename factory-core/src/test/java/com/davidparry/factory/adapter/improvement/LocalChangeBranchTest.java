package com.davidparry.factory.adapter.improvement;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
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
                List.of(new FileEdit("factory-core/src/main/resources/prompts/readiness.jinja", "narrower\n")));

        assertThat(prepared.branch()).isEqualTo("improve/billing/readiness");
        assertThat(prepared.note()).isNull();
        assertThat(prepared.diff()).contains("narrower").doesNotContain("dirty");
        assertThat(gitOut(repository, "rev-parse", "HEAD")).isEqualTo(head);
        assertThat(gitOut(repository, "symbolic-ref", "HEAD")).isEqualTo("refs/heads/main");
        assertThat(gitOut(repository, "status", "--porcelain")).isEqualTo(" M README");
        assertThat(Files.readString(repository.resolve("README"))).isEqualTo("start\ndirty\n");
        assertThat(Files.exists(repository.resolve("factory-core/src/main/resources/prompts/readiness.jinja"))).isFalse();
        assertThat(gitOut(repository, "show", prepared.branch() + ":factory-core/src/main/resources/prompts/readiness.jinja")).contains("narrower");
    }

    @Test
    void aDirectoryThatIsNotARepositoryStillReturnsADiff(@TempDir Path directory) throws Exception {
        Prepared prepared = new LocalChangeBranch(directory).prepare("billing", "readiness",
                List.of(new FileEdit("factory-core/src/main/resources/prompts/readiness.jinja", "narrower\n")));

        assertThat(prepared.branch()).isNull();
        assertThat(prepared.note()).isEqualTo(LocalChangeBranch.LOCAL_FAILED);
        assertThat(prepared.diff()).contains("narrower");
        assertThat(Files.exists(directory.resolve(".git"))).isFalse();
    }

    @Test
    void theRepositoryIsTheNearestFolderWithGitOrTheStartWhenThereIsNone(@TempDir Path directory) throws Exception {
        Path nested = Files.createDirectories(directory.resolve("factory-core/src/main/resources/prompts"));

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
                List.of(new FileEdit("factory-core/src/main/resources/prompts/readiness.jinja", "narrower\n")));

        assertThat(prepared.branch()).isNull();
        assertThat(prepared.note()).isEqualTo(LocalChangeBranch.LOCAL_FAILED + " improve/billing/readiness is checked out.");
        assertThat(prepared.diff()).contains("+narrower");
        assertThat(gitOut(repository, "rev-parse", "HEAD")).isEqualTo(head);
    }

    @Test
    void anEditToATrackedFileDiffsAgainstItAndAnUnchangedFileHasNoDiff(@TempDir Path repository) throws Exception {
        git(repository, "init", "-b", "main");
        Files.createDirectories(repository.resolve("factory-core/src/main/resources/prompts"));
        Files.writeString(repository.resolve("factory-core/src/main/resources/prompts/readiness.jinja"), "broad\n");
        git(repository, "add", "factory-core/src/main/resources/prompts/readiness.jinja");
        git(repository, "commit", "-m", "start");
        LocalChangeBranch local = new LocalChangeBranch(repository);

        assertThat(local.preview(List.of(new FileEdit("factory-core/src/main/resources/prompts/readiness.jinja", "narrower\n")))).isEqualTo("""
                diff --git a/factory-core/src/main/resources/prompts/readiness.jinja b/factory-core/src/main/resources/prompts/readiness.jinja
                --- a/factory-core/src/main/resources/prompts/readiness.jinja
                +++ b/factory-core/src/main/resources/prompts/readiness.jinja
                @@ -1,1 +1,1 @@
                -broad
                +narrower
                """);

        Prepared unchanged = local.prepare("billing", "readiness",
                List.of(new FileEdit("factory-core/src/main/resources/prompts/readiness.jinja", "broad\n")));

        assertThat(unchanged.branch()).isEqualTo("improve/billing/readiness");
        assertThat(unchanged.diff()).isNull();
        assertThat(unchanged.note()).isNull();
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
