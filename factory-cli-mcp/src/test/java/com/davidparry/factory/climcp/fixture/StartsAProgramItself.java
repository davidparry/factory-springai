package com.davidparry.factory.climcp.fixture;

import java.io.IOException;

/** Starts a program past SessionCli, once as a list of arguments, once as a command line, once through a shell. */
public final class StartsAProgramItself {

    public Process start() throws IOException {
        return new ProcessBuilder("ls").start();
    }

    public Process exec() throws IOException {
        return Runtime.getRuntime().exec(new String[] { "ls" });
    }

    public Process shell() throws IOException {
        return new ProcessBuilder("bash", "-c", "ls").start();
    }
}
