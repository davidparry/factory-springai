package com.davidparry.factory.config;

import java.nio.file.Path;
import java.time.Duration;
import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * {@code factory.applications}: which local directories a run may name, how long a public clone
 * may run, and how many clones the cache keeps. An empty {@code roots} list allows the process
 * temp directory, which is where a local start and the tests put a tree. The sandbox is always
 * allowed, whether or not it is listed.
 */
@ConfigurationProperties("factory.applications")
public class ApplicationsProperties {

    private List<String> roots = List.of();

    private Duration cloneTimeout = Duration.ofSeconds(60);

    private int cacheSize = 32;

    public List<String> getRoots() {
        return this.roots;
    }

    public void setRoots(List<String> roots) {
        this.roots = roots == null ? List.of() : List.copyOf(roots);
    }

    public Duration getCloneTimeout() {
        return this.cloneTimeout;
    }

    public void setCloneTimeout(Duration cloneTimeout) {
        this.cloneTimeout = cloneTimeout;
    }

    public int getCacheSize() {
        return this.cacheSize;
    }

    public void setCacheSize(int cacheSize) {
        this.cacheSize = cacheSize;
    }

    /** Configured roots, or none when the default temp directory should stand in. */
    public List<Path> rootPaths() {
        return this.roots.stream().filter(root -> !root.isBlank()).map(Path::of).toList();
    }

    public Duration timeout() {
        return this.cloneTimeout == null || this.cloneTimeout.isNegative() || this.cloneTimeout.isZero()
                ? Duration.ofSeconds(60) : this.cloneTimeout;
    }

    public int size() {
        return this.cacheSize < 1 ? 32 : this.cacheSize;
    }
}
