package com.davidparry.factory.specmcp.project;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Whether this server may run a project's tests, how long one run may take, and the environment a run
 * gets. The environment holds only the variables a build tool needs to find itself, a JDK and its caches,
 * taken from the server's own environment, so a token or password the server was started with never
 * reaches a build the client's repository controls.
 */
public record RunSettings(boolean enabled, Duration timeout, Map<String, String> environment) {

    /** Runs are off unless {@code SPEC_MCP_RUN_ENABLED} is {@code true}. */
    public static final String ENABLED = "SPEC_MCP_RUN_ENABLED";

    /** The longest one run may take, in seconds. */
    public static final String TIMEOUT = "SPEC_MCP_RUN_TIMEOUT";

    /** The variables a run gets, when the server has them. */
    public static final List<String> PASSED = List.of("PATH", "HOME", "USER", "LOGNAME", "LANG", "LC_ALL", "TMPDIR",
            "JAVA_HOME", "MAVEN_HOME", "M2_HOME", "GRADLE_HOME", "GRADLE_USER_HOME");

    /** No runs, which is what a server built without settings gets. */
    public static final RunSettings OFF = new RunSettings(false, Duration.ofSeconds(240), Map.of());

    public RunSettings {
        environment = Map.copyOf(environment);
    }

    /** The settings {@code env}, a process environment, asks for. */
    public static RunSettings from(Map<String, String> env) {
        Map<String, String> passed = new TreeMap<>();
        PASSED.stream().filter(env::containsKey).forEach(name -> passed.put(name, env.get(name)));
        return new RunSettings("true".equals(env.get(ENABLED)),
                Duration.ofSeconds(Long.parseLong(env.getOrDefault(TIMEOUT, "240"))), passed);
    }
}
