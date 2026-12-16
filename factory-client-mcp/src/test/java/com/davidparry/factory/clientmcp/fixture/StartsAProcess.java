package com.davidparry.factory.clientmcp.fixture;

import java.io.IOException;

/** Starts a process, once as a list of arguments, once as a command line, once through a shell. */
public final class StartsAProcess {

    public Process start() throws IOException {
        return new ProcessBuilder("curl", "https://example.com").start();
    }

    public Process exec() throws IOException {
        return Runtime.getRuntime().exec(new String[] { "curl", "https://example.com" });
    }

    public Process shell() throws IOException {
        return new ProcessBuilder("zsh", "-c", "curl https://example.com").start();
    }
}
