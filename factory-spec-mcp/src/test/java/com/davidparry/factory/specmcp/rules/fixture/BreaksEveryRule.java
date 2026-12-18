package com.davidparry.factory.specmcp.rules.fixture;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import com.davidparry.factory.specmcp.tools.SpecTools;

/**
 * A rules class that does everything the module's architecture forbids: it reaches up into the tools, opens
 * the disk, writes a file itself, prints to standard output and starts processes.
 */
public final class BreaksEveryRule {

    private BreaksEveryRule() {
    }

    public static void run(Path root) throws IOException {
        System.out.println(new SpecTools(root));
        Files.writeString(root.resolve("requirements.json"), "{}");
        new ProcessBuilder("mvn", "test").directory(root.toFile()).start();
        Runtime.getRuntime().exec(new String[] { "gradle", "test" });
    }
}
