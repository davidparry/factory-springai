package com.davidparry.factory.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * How long a finished pass's replay is kept, and whether a code or configuration judgment opens a
 * remote pull request. A local branch is created either way. The replay backend is
 * {@code factory.improvement.backend}, not this type.
 */
@ConfigurationProperties("factory.improvement")
public class ImprovementProperties {

    private int retentionDays = 90;

    private boolean enabled = true;

    private final Git git = new Git();

    public int getRetentionDays() {
        return this.retentionDays;
    }

    public void setRetentionDays(int retentionDays) {
        this.retentionDays = retentionDays;
    }

    /** The worker thread starts when this is true. Tests that script the model turn it off. */
    public boolean isEnabled() {
        return this.enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public Git getGit() {
        return this.git;
    }

    /**
     * A remote pull request is opened only when {@code enabled} and the token secret resolves. The
     * local branch uses {@code workspace}, or the process directory when that is empty.
     */
    public static class Git {

        private boolean enabled;

        private String repository = "davidparry/factory-springai";

        private String base = "trunk";

        private String tokenSecret = "factory-github-token";

        private String workspace = "";

        public boolean isEnabled() {
            return this.enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public String getRepository() {
            return this.repository;
        }

        public void setRepository(String repository) {
            this.repository = repository;
        }

        public String getBase() {
            return this.base;
        }

        public void setBase(String base) {
            this.base = base;
        }

        public String getTokenSecret() {
            return this.tokenSecret;
        }

        public void setTokenSecret(String tokenSecret) {
            this.tokenSecret = tokenSecret;
        }

        public String getWorkspace() {
            return this.workspace;
        }

        public void setWorkspace(String workspace) {
            this.workspace = workspace;
        }
    }

    public Duration retention() {
        return Duration.ofDays(this.retentionDays);
    }
}
