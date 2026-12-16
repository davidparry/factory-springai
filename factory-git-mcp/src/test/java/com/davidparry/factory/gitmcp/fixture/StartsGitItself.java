package com.davidparry.factory.gitmcp.fixture;

import java.io.IOException;

/** Starts git past ProcessCommands, once as a list of arguments, once as a command line, once through a shell. */
public final class StartsGitItself {

    public Process start() throws IOException {
        return new ProcessBuilder("git", "status").start();
    }

    public Process exec() throws IOException {
        return Runtime.getRuntime().exec(new String[] { "git", "status" });
    }

    public Process shell() throws IOException {
        return new ProcessBuilder("sh", "-c", "git status").start();
    }
}
