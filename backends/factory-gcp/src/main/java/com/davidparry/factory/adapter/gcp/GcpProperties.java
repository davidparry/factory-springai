package com.davidparry.factory.adapter.gcp;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * {@code factory.gcp}: the project the GCP adapters use and, for an emulator, its endpoint. With no
 * endpoint they call Google's own APIs with Application Default Credentials, the way Google's
 * clients do when no {@code *_EMULATOR_HOST} is set. The project is required once a GCP bean is
 * built; local boot builds none.
 */
@ConfigurationProperties("factory.gcp")
public class GcpProperties {

    private String endpoint = "";

    private String project = "";

    public String getEndpoint() {
        return this.endpoint;
    }

    public void setEndpoint(String endpoint) {
        this.endpoint = endpoint;
    }

    public String getProject() {
        return this.project;
    }

    public void setProject(String project) {
        this.project = project;
    }

    boolean emulated() {
        return this.endpoint != null && !this.endpoint.isBlank();
    }

    String requiredProject() {
        if (this.project == null || this.project.isBlank()) {
            throw new IllegalStateException("factory.gcp.project is required when a component uses gcp or firestore");
        }
        return this.project;
    }
}
