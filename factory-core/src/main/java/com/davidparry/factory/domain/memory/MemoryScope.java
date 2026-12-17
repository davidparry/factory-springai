package com.davidparry.factory.domain.memory;

import java.util.Objects;

/**
 * Whose memory a record is, derived on the server and never taken from a request: the tenant and the
 * factory from {@code factory.memory.scope.*}, the project from {@code factory.requirements.project},
 * and the repository the run read, when its start named one. The factory serves one tenant, so the
 * first three are fixed for an instance; records carry them so that memory kept apart today stays
 * apart once several share a store.
 *
 * @param repository the application the run read, or {@code null} when its start named none
 */
public record MemoryScope(String tenant, String factory, String project, String repository) {

    public MemoryScope {
        tenant = required(tenant, "tenant");
        factory = required(factory, "factory");
        project = required(project, "project");
        repository = repository == null || repository.isBlank() ? null : repository.strip();
    }

    /** The same scope for a run that read {@code repository}, or none when it is blank. */
    public MemoryScope withRepository(String repository) {
        return new MemoryScope(this.tenant, this.factory, this.project, repository);
    }

    /** Whether {@code other} is the same tenant, factory and project, whatever repository either read. */
    public boolean sharesProject(MemoryScope other) {
        Objects.requireNonNull(other, "other");
        return this.tenant.equals(other.tenant) && this.factory.equals(other.factory)
                && this.project.equals(other.project);
    }

    private static String required(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("A memory scope needs a " + name);
        }
        return value.strip();
    }
}
