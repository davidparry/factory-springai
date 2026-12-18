package com.davidparry.factory.specmcp.project.runner;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;

/**
 * A run's output, read on a thread of its own as it is written so the child never blocks on a full pipe:
 * the last {@link #LIMIT} characters, kept for a run that broke, and whether a line said the build did not
 * compile.
 */
final class Output {

    static final int LIMIT = 8000;

    private final StringBuilder tail = new StringBuilder();

    private final List<String> compileFailures;

    private final Thread reader;

    private boolean compiled = true;

    private Output(InputStream stream, List<String> compileFailures) {
        this.compileFailures = compileFailures;
        this.reader = Thread.ofVirtual().name("test-run-output").unstarted(() -> read(stream));
    }

    /** Start reading {@code stream}, a line carrying any of {@code compileFailures} marking the build as broken. */
    static Output read(InputStream stream, List<String> compileFailures) {
        Output output = new Output(stream, compileFailures);
        output.reader.start();
        return output;
    }

    private void read(InputStream stream) {
        try (BufferedReader lines = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            for (String line = lines.readLine(); line != null; line = lines.readLine()) {
                add(line);
            }
        }
        catch (IOException ex) {
            add("[the output could not be read to its end: " + ex.getMessage() + "]");
        }
    }

    private synchronized void add(String line) {
        if (this.compileFailures.stream().anyMatch(line::contains)) {
            this.compiled = false;
        }
        this.tail.append(line).append('\n');
        if (this.tail.length() > LIMIT) {
            this.tail.delete(0, this.tail.length() - LIMIT);
        }
    }

    /** Wait up to {@code wait} for the output to end, which it does when the run and every process it started exit. */
    void await(Duration wait) {
        try {
            this.reader.join(wait);
        }
        catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
    }

    /** Whether no line so far said the build did not compile. */
    synchronized boolean compiled() {
        return this.compiled;
    }

    /** The last {@link #LIMIT} characters read so far. */
    synchronized String tail() {
        return this.tail.toString();
    }
}
