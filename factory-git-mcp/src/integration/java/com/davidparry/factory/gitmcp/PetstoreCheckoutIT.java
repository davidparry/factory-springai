package com.davidparry.factory.gitmcp;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Checks out the public petstore repository the caller passes, writes a file, and commits only when
 * this machine can already log in to GitHub over SSH. Nothing is pushed.
 */
class PetstoreCheckoutIT {

    private static final String URL = "https://github.com/davidparry/petstore-factory";

    private static final String MESSAGE = "Record a local Git MCP checkout probe";

    @TempDir
    Path root;

    @Test
    void theCallerPassesThePublicPetstoreUrl() throws Exception {
        GitWorkspace workspace = new GitWorkspace(this.root, new ProcessCommands(), GitHubPages.network());
        String remoteBefore = remoteHead();

        String checkedOut = workspace.cloneRepository(URL);

        Path checkout = this.root.resolve("davidparry").resolve("petstore-factory");
        assertThat(checkedOut).contains(URL).contains(checkout.toString());
        assertThat(workspace.writeFile(URL, "git-mcp-probe.txt", "local checkout probe\n")).contains("git-mcp-probe.txt");
        assertThat(Files.readString(checkout.resolve("git-mcp-probe.txt"))).isEqualTo("local checkout probe\n");
        try {
            assertThat(workspace.commit(URL, MESSAGE)).startsWith("Committed in ");
            assertThat(show(checkout)).isEqualTo("local checkout probe\n");
            assertThat(subject(checkout)).isEqualTo(MESSAGE);
            assertThat(workspace.status(URL)).doesNotContain("git-mcp-probe.txt");
            assertThat(remoteHead()).isEqualTo(remoteBefore);
        }
        catch (IllegalArgumentException ex) {
            assertThat(ex).hasMessage("This machine cannot log in to the host over SSH, so the checkout stays uncommitted.");
            assertThat(sshAuthenticates()).isFalse();
            assertThat(Files.readString(checkout.resolve("git-mcp-probe.txt"))).isEqualTo("local checkout probe\n");
        }
    }

    private static String remoteHead() {
        GitWorkspace.CommandResult result = new ProcessCommands().run(
                List.of("git", "-c", "credential.helper=", "ls-remote", "--exit-code", URL, "HEAD"), true);
        assertThat(result.exit()).isZero();
        return result.out().strip().split("\\s+")[0];
    }

    private static String show(Path checkout) {
        GitWorkspace.CommandResult result = new ProcessCommands().run(
                List.of("git", "-C", checkout.toString(), "show", "HEAD:git-mcp-probe.txt"), false);
        assertThat(result.exit()).isZero();
        return result.out();
    }

    private static String subject(Path checkout) {
        GitWorkspace.CommandResult result = new ProcessCommands().run(
                List.of("git", "-C", checkout.toString(), "log", "-1", "--format=%s"), false);
        assertThat(result.exit()).isZero();
        return result.out().strip();
    }

    private static boolean sshAuthenticates() {
        GitWorkspace.CommandResult result = new ProcessCommands(Duration.ofSeconds(20)).run(
                List.of("ssh", "-o", "BatchMode=yes", "-o", "StrictHostKeyChecking=accept-new", "-T", "git@github.com"),
                false);
        return result.exit() == 0 || result.text().contains("successfully authenticated");
    }
}
