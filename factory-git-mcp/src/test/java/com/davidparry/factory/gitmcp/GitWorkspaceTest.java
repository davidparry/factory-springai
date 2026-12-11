package com.davidparry.factory.gitmcp;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GitWorkspaceTest {

    private static final String PETSTORE = "https://github.com/davidparry/petstore-factory";

    @TempDir
    Path root;

    @Test
    void aMissingUrlIsRefused() {
        GitTools tools = tools(new ScriptedCommands(), uri -> "");

        assertThatThrownBy(() -> tools.cloneRepository(null)).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("A repository url is required.");
        assertThatThrownBy(() -> tools.cloneRepository("  ")).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("A repository url is required.");
    }

    @Test
    void sshHttpAndLocalUrlsAreRefused() {
        GitTools tools = tools(new ScriptedCommands(), uri -> "");

        assertThatThrownBy(() -> tools.cloneRepository("ssh://git@github.com/davidparry/petstore-factory.git"))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("The repository url has to be https.");
        assertThatThrownBy(() -> tools.cloneRepository("git@github.com:davidparry/petstore-factory.git"))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("The repository url has to be https.");
        assertThatThrownBy(() -> tools.cloneRepository("http://github.com/davidparry/petstore-factory"))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("The repository url has to be https.");
        assertThatThrownBy(() -> tools.cloneRepository("file:///tmp/petstore-factory"))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("The repository url has to be https.");
        assertThatThrownBy(() -> tools.cloneRepository("/tmp/petstore-factory"))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("The repository url has to be https.");
        assertThatThrownBy(() -> tools.cloneRepository("https://user:secret@github.com/davidparry/petstore-factory"))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("The repository url has to be https.");
    }

    @Test
    void aPrivateGitHubPayloadIsRefusedBeforeGitRuns() {
        ScriptedCommands commands = new ScriptedCommands();
        GitTools tools = tools(commands, uri -> "{\"private\": true}");

        assertThatThrownBy(() -> tools.cloneRepository(PETSTORE)).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("The repository is not public.");
        assertThat(commands.commands).isEmpty();
    }

    @Test
    void aPublicRepositoryIsClonedAnonymouslyAndAPathOutsideTheCheckoutIsRefused() throws IOException {
        ScriptedCommands commands = new ScriptedCommands();
        GitTools tools = tools(commands, uri -> "{\"private\": false}");

        String checkedOut = tools.cloneRepository(PETSTORE + ".git");

        Path checkout = root.resolve("davidparry").resolve("petstore-factory");
        assertThat(checkedOut).isEqualTo("Checked out " + PETSTORE + " at " + checkout + ".");
        assertThat(commands.commands.getFirst()).contains("credential.helper=", "ls-remote");
        assertThat(commands.anonymous.getFirst()).isTrue();
        assertThat(commands.commands).noneMatch(command -> String.join(" ", command).contains("password"));
        assertThat(tools.cloneRepository(PETSTORE)).isEqualTo("Already checked out at " + checkout + ".");
        assertThat(commands.commands.stream().filter(command -> command.contains("clone")).count()).isEqualTo(1);
        assertThat(tools.writeFile(PETSTORE, "notes/probe.txt", "local only")).contains("Wrote notes/probe.txt");
        assertThat(Files.readString(checkout.resolve("notes/probe.txt"))).isEqualTo("local only");
        assertThat(tools.repositoryStatus(PETSTORE)).contains("## main");
        assertThatThrownBy(() -> tools.writeFile(PETSTORE, "../secret", "no")).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("The path is outside the checkout.");
        assertThatThrownBy(() -> tools.writeFile(PETSTORE, "/tmp/secret", "no"))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("The path is outside the checkout.");
        assertThatThrownBy(() -> tools.writeFile(PETSTORE, ".git/config", "no"))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("The path cannot change git metadata.");
    }

    @Test
    void aSessionIdChecksTheRepositoryOutUnderThatFolderAndReusesIt() throws IOException {
        ScriptedCommands commands = new ScriptedCommands();
        GitTools tools = tools(commands, uri -> "{\"private\": false}");
        String session = "01b424cf-80d2-4375-ba77-872b87393d5d";

        String checkedOut = tools.cloneRepository(PETSTORE, session);

        Path checkout = root.resolve(session).resolve("petstore-factory");
        assertThat(checkedOut).isEqualTo("Checked out " + PETSTORE + " at " + checkout + ".");
        assertThat(tools.cloneRepository(PETSTORE, " " + session + " ")).isEqualTo("Already checked out at " + checkout + ".");
        assertThat(commands.commands.stream().filter(command -> command.contains("clone")).count()).isEqualTo(1);
        assertThat(tools.writeFile(PETSTORE, session, "notes/probe.txt", "local only")).contains(checkout.toString());
        assertThat(Files.readString(checkout.resolve("notes/probe.txt"))).isEqualTo("local only");
        assertThat(tools.repositoryStatus(PETSTORE, session)).contains("## main");
        assertThat(tools.commit(PETSTORE, session, "Record the probe")).contains(checkout.toString());
        assertThat(tools.cloneRepository(PETSTORE, "  ")).contains(root.resolve("davidparry").resolve("petstore-factory").toString());
        assertThatThrownBy(() -> tools.cloneRepository(PETSTORE, "..")).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("The session id has to be one path segment.");
        assertThatThrownBy(() -> tools.cloneRepository(PETSTORE, ".")).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("The session id has to be one path segment.");
        assertThatThrownBy(() -> tools.cloneRepository(PETSTORE, "a/b")).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("The session id has to be one path segment.");
    }

    @Test
    void aHostThatIsNotGitHubSkipsTheGitHubPayload() {
        ScriptedCommands commands = new ScriptedCommands();
        GitTools tools = tools(commands, uri -> {
            throw new IOException("GitHub was asked about " + uri);
        });

        assertThat(tools.cloneRepository("https://example.com/acme/widget")).contains("Checked out");
        assertThat(commands.commands).isNotEmpty();
    }

    @Test
    void commitIsRefusedWhenSshLoginFails() {
        ScriptedCommands commands = new ScriptedCommands();
        commands.sshAuthenticated = false;
        GitTools tools = tools(commands, uri -> "{\"private\": false}");
        tools.cloneRepository(PETSTORE);
        tools.writeFile(PETSTORE, "probe.txt", "local");

        assertThatThrownBy(() -> tools.commit(PETSTORE, "Record the probe")).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("This machine cannot log in to the host over SSH, so the checkout stays uncommitted.");
        assertThat(commands.commands).noneMatch(command -> command.contains("commit"));
    }

    @Test
    void commitRunsWhenSshLoginSucceedsAndTheCommandLineHasNoPassword() {
        ScriptedCommands commands = new ScriptedCommands();
        GitTools tools = tools(commands, uri -> "{\"private\": false}");
        tools.cloneRepository(PETSTORE);
        tools.writeFile(PETSTORE, "probe.txt", "local");

        assertThat(tools.commit(PETSTORE, "Record the probe")).startsWith("Committed in ");

        assertThat(commands.commands).anyMatch(command -> command.contains("commit") && command.contains("Record the probe"));
        assertThat(commands.commands).noneMatch(command -> command.contains("push"));
        assertThat(commands.commands).noneMatch(command -> String.join(" ", command).toLowerCase().contains("password"));
        assertThat(commands.anonymous).filteredOn(anonymous -> anonymous).isNotEmpty();
    }

    @Test
    void commitIsRefusedWhenGitHasNoAuthor() {
        ScriptedCommands commands = new ScriptedCommands();
        commands.userName = null;
        GitTools tools = tools(commands, uri -> "{\"private\": false}");
        tools.cloneRepository(PETSTORE);
        tools.writeFile(PETSTORE, "probe.txt", "local");

        assertThatThrownBy(() -> tools.commit(PETSTORE, "Record the probe")).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("git user.name is not set.");
        assertThat(commands.commands).noneMatch(command -> command.contains("commit"));
    }

    @Test
    void aFailedCloneRemovesThePartialCheckout() {
        ScriptedCommands commands = new ScriptedCommands();
        commands.cloneExit = 128;
        GitTools tools = tools(commands, uri -> "{\"private\": false}");

        assertThatThrownBy(() -> tools.cloneRepository(PETSTORE)).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("The repository could not be read without logging in.");
        assertThat(root.resolve("davidparry").resolve("petstore-factory")).doesNotExist();
    }

    @Test
    void commitAndStatusRefuseACheckoutThatIsNotReady() {
        ScriptedCommands commands = new ScriptedCommands();
        GitTools tools = tools(commands, uri -> "{\"private\": false}");

        assertThatThrownBy(() -> tools.commit(PETSTORE, "  ")).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("A commit message is required.");
        assertThatThrownBy(() -> tools.repositoryStatus(PETSTORE)).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("The repository is not checked out.");
        assertThatThrownBy(() -> tools.writeFile(PETSTORE, " ", "x")).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("A file path is required.");
        tools.cloneRepository(PETSTORE);
        commands.userEmail = null;
        assertThatThrownBy(() -> tools.commit(PETSTORE, "Record the probe")).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("git user.email is not set.");
        commands.userEmail = "java@davidparry.com";
        commands.commitExit = 1;
        assertThatThrownBy(() -> tools.commit(PETSTORE, "Record the probe")).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("There is nothing to commit.");
    }

    @Test
    void aUrlWithoutAnOwnerAndANameIsRefused() {
        GitTools tools = tools(new ScriptedCommands(), uri -> "{\"private\": false}");

        assertThatThrownBy(() -> tools.cloneRepository("https://github.com/davidparry"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("The repository url needs a host and an owner and a name.");
        assertThatThrownBy(() -> tools.cloneRepository("https://github.com/davidparry/petstore-factory/tree"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("The repository url needs a host and an owner and a name.");
        assertThatThrownBy(() -> tools.cloneRepository("https://github.com/davidparry/.git"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("The repository url needs a host and an owner and a name.");
        assertThatThrownBy(() -> tools.cloneRepository("https://github.com/bad$name/repo"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("The repository url needs a host and an owner and a name.");
    }

    @Test
    void aReadThatNeedsALoginAndABrokenCheckoutAreRefused() throws IOException {
        ScriptedCommands commands = new ScriptedCommands();
        commands.remoteExit = 128;
        GitTools hidden = tools(commands, uri -> "{\"private\": false}");
        assertThatThrownBy(() -> hidden.cloneRepository(PETSTORE)).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("The repository could not be read without logging in.");

        ScriptedCommands down = new ScriptedCommands();
        GitTools unread = tools(down, uri -> {
            throw new IOException("down");
        });
        assertThatThrownBy(() -> unread.cloneRepository(PETSTORE)).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("The repository's visibility could not be read.");

        ScriptedCommands ready = new ScriptedCommands();
        GitTools tools = tools(ready, uri -> "{\"private\": false}");
        tools.cloneRepository(PETSTORE + "/");
        assertThatThrownBy(() -> tools.writeFile(PETSTORE, "probe.txt", null)).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("The file contents are required.");
        ready.statusExit = 2;
        assertThatThrownBy(() -> tools.repositoryStatus(PETSTORE)).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("The checkout status could not be read.");
        ready.statusExit = 0;
        ready.addExit = 1;
        assertThatThrownBy(() -> tools.commit(PETSTORE, "Record the probe")).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("The checkout could not be staged.");
        ready.addExit = 0;
        ready.commitExit = 1;
        ready.commitErr = "fatal: unable to commit";
        assertThatThrownBy(() -> tools.commit(PETSTORE, "Record the probe")).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("The checkout could not be committed.");

        Path stranger = root.resolve("davidparry").resolve("other");
        Files.createDirectories(stranger);
        ScriptedCommands occupied = new ScriptedCommands();
        GitTools other = tools(occupied, uri -> "{\"private\": false}");
        assertThatThrownBy(() -> other.cloneRepository("https://github.com/davidparry/other"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("The checkout already belongs to a different repository.");
    }

    @Test
    void aCheckoutThatBelongsToAnotherRepositoryIsRefused() throws IOException {
        ScriptedCommands commands = new ScriptedCommands();
        Path checkout = root.resolve("davidparry").resolve("petstore-factory");
        Files.createDirectories(checkout);
        commands.origins.put(checkout.toString(), "https://github.com/other/repo");
        GitTools tools = tools(commands, uri -> "{\"private\": false}");

        assertThatThrownBy(() -> tools.cloneRepository(PETSTORE)).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("The checkout already belongs to a different repository.");
    }

    @Test
    void aBlankWorkspaceRootUsesTheHomeDirectory() {
        Path home = Path.of("/home/dev");

        assertThat(GitWorkspace.local(null, home.toString()).root())
                .isEqualTo(home.resolve(".factory").resolve("git-mcp").toAbsolutePath().normalize());
        assertThat(GitWorkspace.local("  ", home.toString()).root())
                .isEqualTo(home.resolve(".factory").resolve("git-mcp").toAbsolutePath().normalize());
        assertThat(GitWorkspace.local("/tmp/git-root", home.toString()).root())
                .isEqualTo(Path.of("/tmp/git-root").toAbsolutePath().normalize());
    }

    @Test
    void aUrlWithAQueryAFragmentOrNoHostIsRefused() {
        GitTools tools = tools(new ScriptedCommands(), uri -> "{\"private\": false}");

        assertThatThrownBy(() -> tools.cloneRepository("https://github.com/davidparry/petstore-factory?ref=1"))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("The repository url has to be https.");
        assertThatThrownBy(() -> tools.cloneRepository("https://github.com/davidparry/petstore-factory#readme"))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("The repository url has to be https.");
        assertThatThrownBy(() -> tools.cloneRepository("https:///davidparry/petstore-factory"))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("The repository url has to be https.");
        assertThatThrownBy(() -> tools.cloneRepository("https://[::1]/davidparry/petstore-factory"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("The repository url needs a host and an owner and a name.");
        assertThatThrownBy(() -> tools.cloneRepository("https://github.com"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("The repository url needs a host and an owner and a name.");
        assertThatThrownBy(() -> tools.cloneRepository("https://github.com/../petstore-factory"))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("The checkout is outside the workspace.");
    }

    @Test
    void aCheckoutDirectoryThatCannotBeCreatedIsRefused() throws IOException {
        Files.writeString(this.root.resolve("davidparry"), "not a directory");
        GitTools tools = tools(new ScriptedCommands(), uri -> "{\"private\": false}");

        assertThatThrownBy(() -> tools.cloneRepository(PETSTORE)).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("The checkout directory could not be created.");
    }

    @Test
    void aFailedCloneLeavesAnExistingFileInPlace() throws IOException {
        Path file = this.root.resolve("davidparry").resolve("petstore-factory");
        Files.createDirectories(file.getParent());
        Files.writeString(file, "not a checkout");
        ScriptedCommands commands = new ScriptedCommands();
        commands.cloneExit = 128;
        commands.materialize = false;
        GitTools tools = tools(commands, uri -> "{\"private\": false}");

        assertThatThrownBy(() -> tools.cloneRepository(PETSTORE)).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("The repository could not be read without logging in.");
        assertThat(Files.readString(file)).isEqualTo("not a checkout");
    }

    @Test
    void aFailedCloneWithNothingWrittenHasNothingToRemove() {
        ScriptedCommands commands = new ScriptedCommands();
        commands.cloneExit = 128;
        commands.materialize = false;
        GitTools tools = tools(commands, uri -> "{\"private\": false}");

        assertThatThrownBy(() -> tools.cloneRepository(PETSTORE)).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("The repository could not be read without logging in.");
        assertThat(this.root.resolve("davidparry").resolve("petstore-factory")).doesNotExist();
    }

    @Test
    void aFileThatCannotBeWrittenIsRefused() throws IOException {
        ScriptedCommands commands = new ScriptedCommands();
        GitTools tools = tools(commands, uri -> "{\"private\": false}");
        tools.cloneRepository(PETSTORE);
        Path checkout = this.root.resolve("davidparry").resolve("petstore-factory");
        Files.writeString(checkout.resolve("blocked"), "not a directory");

        assertThatThrownBy(() -> tools.writeFile(PETSTORE, "blocked/probe.txt", "local"))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("The file could not be written.");
    }

    @Test
    void aNullPathAndANullCommitMessageAreRefused() {
        ScriptedCommands commands = new ScriptedCommands();
        GitTools tools = tools(commands, uri -> "{\"private\": false}");
        tools.cloneRepository(PETSTORE);

        assertThatThrownBy(() -> tools.writeFile(PETSTORE, null, "local")).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("A file path is required.");
        assertThatThrownBy(() -> tools.commit(PETSTORE, null)).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("A commit message is required.");
    }

    @Test
    void theSingleArgumentCallsUseNoSession() {
        ScriptedCommands commands = new ScriptedCommands();
        GitWorkspace workspace = new GitWorkspace(this.root, commands, uri -> "{\"private\": false}");

        assertThat(workspace.cloneRepository(PETSTORE)).contains("Checked out");
        assertThat(workspace.writeFile(PETSTORE, "probe.txt", "local")).contains("Wrote");
        assertThat(workspace.status(PETSTORE)).contains("## main");
        assertThat(workspace.commit(PETSTORE, "Record the probe")).startsWith("Committed");
    }

    @Test
    void aFailedCloneThatCannotBeRemovedIsRefused() throws Exception {
        ScriptedCommands commands = new ScriptedCommands();
        commands.cloneExit = 128;
        commands.lockPartial = true;
        GitTools tools = tools(commands, uri -> "{\"private\": false}");
        Path partial = this.root.resolve("davidparry").resolve("petstore-factory").resolve("partial");
        try {
            assertThatThrownBy(() -> tools.cloneRepository(PETSTORE)).isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("The failed checkout could not be removed.");
        }
        finally {
            new ProcessBuilder("chflags", "nouchg", partial.toString()).start().waitFor();
        }
    }

    @Test
    void aFailedCloneWhoseDirectoryCannotBeListedIsRefused() throws Exception {
        ScriptedCommands commands = new ScriptedCommands();
        commands.cloneExit = 128;
        commands.hideDirectory = true;
        GitTools tools = tools(commands, uri -> "{\"private\": false}");
        Path directory = this.root.resolve("davidparry").resolve("petstore-factory");
        try {
            assertThatThrownBy(() -> tools.cloneRepository(PETSTORE)).isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("The failed checkout could not be removed.");
        }
        finally {
            directory.toFile().setReadable(true, false);
            directory.toFile().setExecutable(true, false);
        }
    }

    @Test
    void commitAcceptsAnSshLoginThatExitsZero() {
        ScriptedCommands commands = new ScriptedCommands();
        commands.sshExitZero = true;
        GitTools tools = tools(commands, uri -> "{\"private\": false}");
        tools.cloneRepository(PETSTORE);
        tools.writeFile(PETSTORE, "probe.txt", "local");

        assertThat(tools.commit(PETSTORE, "Record the probe")).startsWith("Committed in ");
    }

    private GitTools tools(ScriptedCommands commands, GitWorkspace.Pages pages) {
        return new GitTools(new GitWorkspace(this.root, commands, pages));
    }

    /** A git and ssh stand-in that records every command and never stores a password. */
    private static final class ScriptedCommands implements GitWorkspace.Commands {

        private final List<List<String>> commands = new ArrayList<>();

        private final List<Boolean> anonymous = new ArrayList<>();

        private final Map<String, String> origins = new java.util.HashMap<>();

        private boolean sshAuthenticated = true;

        private boolean sshExitZero;

        private boolean materialize = true;

        private boolean lockPartial;

        private boolean hideDirectory;

        private String userName = "davidparry";

        private String userEmail = "java@davidparry.com";

        private int cloneExit;

        private int commitExit;

        private int remoteExit;

        private int statusExit;

        private int addExit;

        private String commitErr = "nothing to commit, working tree clean";

        @Override
        public GitWorkspace.CommandResult run(List<String> command, boolean anonymousGit) {
            this.commands.add(List.copyOf(command));
            this.anonymous.add(anonymousGit);
            if ("ssh".equals(command.get(0))) {
                if (this.sshExitZero) {
                    return new GitWorkspace.CommandResult(0, "", "");
                }
                if (this.sshAuthenticated) {
                    return new GitWorkspace.CommandResult(1, "",
                            "Hi davidparry! You've successfully authenticated, but GitHub does not provide shell access.");
                }
                return new GitWorkspace.CommandResult(255, "", "Permission denied (publickey).");
            }
            if (command.contains("ls-remote")) {
                return this.remoteExit == 0 ? new GitWorkspace.CommandResult(0, "0123456789abcdef\tHEAD\n", "")
                        : new GitWorkspace.CommandResult(this.remoteExit, "", "fatal: authentication required");
            }
            if (command.contains("clone")) {
                String destination = command.get(command.size() - 1);
                if (this.materialize && this.cloneExit == 0) {
                    this.origins.put(destination, command.get(command.size() - 2));
                    try {
                        Files.createDirectories(Path.of(destination));
                    }
                    catch (IOException ex) {
                        throw new IllegalStateException(ex);
                    }
                }
                else if (this.materialize) {
                    try {
                        Path directory = Path.of(destination);
                        Files.createDirectories(directory);
                        if (this.hideDirectory) {
                            directory.toFile().setReadable(false, false);
                            directory.toFile().setExecutable(false, false);
                        }
                        else {
                            Path partial = directory.resolve("partial");
                            Files.writeString(partial, "x");
                            if (this.lockPartial) {
                                new ProcessBuilder("chflags", "uchg", partial.toString()).start().waitFor();
                            }
                        }
                    }
                    catch (IOException | InterruptedException ex) {
                        throw new IllegalStateException(ex);
                    }
                }
                return new GitWorkspace.CommandResult(this.cloneExit, "", this.cloneExit == 0 ? "" : "fatal: refused");
            }
            if (command.contains("get-url")) {
                String destination = command.get(command.indexOf("-C") + 1);
                String origin = this.origins.get(destination);
                return origin == null ? new GitWorkspace.CommandResult(2, "", "No such remote")
                        : new GitWorkspace.CommandResult(0, origin + "\n", "");
            }
            if (command.contains("status")) {
                return this.statusExit == 0 ? new GitWorkspace.CommandResult(0, "## main\n", "")
                        : new GitWorkspace.CommandResult(this.statusExit, "", "fatal: not a repository");
            }
            if (command.contains("user.name")) {
                return this.userName == null ? new GitWorkspace.CommandResult(1, "", "")
                        : new GitWorkspace.CommandResult(0, this.userName + "\n", "");
            }
            if (command.contains("user.email")) {
                return this.userEmail == null ? new GitWorkspace.CommandResult(1, "", "")
                        : new GitWorkspace.CommandResult(0, this.userEmail + "\n", "");
            }
            if (command.contains("add")) {
                return new GitWorkspace.CommandResult(this.addExit, "", this.addExit == 0 ? "" : "fatal: pathspec");
            }
            if (command.contains("commit")) {
                return new GitWorkspace.CommandResult(this.commitExit, "", this.commitExit == 0 ? "" : this.commitErr);
            }
            return new GitWorkspace.CommandResult(1, "", "unexpected " + command);
        }
    }
}
