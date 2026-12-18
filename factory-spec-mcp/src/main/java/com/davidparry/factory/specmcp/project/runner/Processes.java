package com.davidparry.factory.specmcp.project.runner;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

/**
 * How a test run's process is started. The system's starts it with exactly the environment given, its
 * error output merged into its output, and its input, output and error on pipes of their own, so the child
 * never reads or writes the standard streams the protocol is carried on.
 */
@FunctionalInterface
public interface Processes {

    /** Start {@code command} in {@code directory} with {@code environment} and nothing else. */
    Process start(List<String> command, Path directory, Map<String, String> environment) throws IOException;

    /** The processes of the operating system. */
    static Processes system() {
        return (command, directory, environment) -> {
            ProcessBuilder builder = new ProcessBuilder(command).directory(directory.toFile())
                .redirectInput(ProcessBuilder.Redirect.PIPE).redirectOutput(ProcessBuilder.Redirect.PIPE)
                .redirectErrorStream(true);
            builder.environment().clear();
            builder.environment().putAll(environment);
            return builder.start();
        };
    }
}
