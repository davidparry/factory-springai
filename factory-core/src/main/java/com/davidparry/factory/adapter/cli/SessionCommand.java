package com.davidparry.factory.adapter.cli;

import java.util.List;

/**
 * Runs one program in the session directory the command server was started with.
 */
@FunctionalInterface
public interface SessionCommand {

    String run(String command, List<String> arguments);
}
