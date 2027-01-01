package com.davidparry.factory.specmcp.project;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Whether this server may run a project's tests, how long one run may take, where the build runs, and the
 * environment a run gets. The environment holds only the variables a build tool needs to find itself, a
 * JDK and its caches, taken from the server's own environment, so a token or password the server was
 * started with never reaches a build the client's repository controls. Builds run in a container unless
 * {@code SPEC_MCP_RUN_SANDBOX} is {@code host}.
 */
public record RunSettings(boolean enabled, Duration timeout, Map<String, String> environment, String sandbox) {

    /** Runs are off unless {@code SPEC_MCP_RUN_ENABLED} is {@code true}. */
    public static final String ENABLED = "SPEC_MCP_RUN_ENABLED";

    /** The longest one run may take, in seconds. */
    public static final String TIMEOUT = "SPEC_MCP_RUN_TIMEOUT";

    /** {@code docker} (the default) or {@code host}. Host execution is an explicit opt-in. */
    public static final String SANDBOX = "SPEC_MCP_RUN_SANDBOX";

    /** A hardened {@code docker run} of the checkout. */
    public static final String DOCKER = "docker";

    /** The build on this host, as the factory's user. */
    public static final String HOST = "host";

    /** The variables a run gets, when the server has them. */
    public static final List<String> PASSED = List.of("PATH", "HOME", "USER", "LOGNAME", "LANG", "LC_ALL", "TMPDIR",
            "JAVA_HOME", "MAVEN_HOME", "M2_HOME", "GRADLE_HOME", "GRADLE_USER_HOME", "DOCKER_HOST", "DOCKER_CONFIG",
            "DOCKER_TLS_VERIFY", "DOCKER_CERT_PATH", "DOCKER_CONTEXT");

    /** No runs, which is what a server built without settings gets. */
    public static final RunSettings OFF = new RunSettings(false, Duration.ofSeconds(240), Map.of());

    public RunSettings {
        environment = Map.copyOf(environment);
        sandbox = HOST.equals(sandbox) ? HOST : DOCKER;
    }

    /** Host execution, for tests that start a real build on this machine. */
    public RunSettings(boolean enabled, Duration timeout, Map<String, String> environment) {
        this(enabled, timeout, environment, HOST);
    }

    /** Whether a run is a container rather than a process of this host. */
    public boolean docker() {
        return DOCKER.equals(this.sandbox);
    }

    /** The settings {@code env}, a process environment, asks for. */
    public static RunSettings from(Map<String, String> env) {
        Map<String, String> passed = new TreeMap<>();
        PASSED.stream().filter(env::containsKey).forEach(name -> passed.put(name, env.get(name)));
        return new RunSettings("true".equals(env.get(ENABLED)),
                Duration.ofSeconds(Long.parseLong(env.getOrDefault(TIMEOUT, "240"))), passed,
                env.getOrDefault(SANDBOX, DOCKER));
    }
}
