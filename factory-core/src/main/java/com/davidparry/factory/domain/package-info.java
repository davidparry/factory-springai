/**
 * Cloud-neutral core: the agents' ids, roles and try limits and the rules that hold a run for a
 * person, a run's ports and records, the design outputs and their checks, the readiness verdict
 * and its post-check, the ids memory is kept under, and the improvement workflow's store and
 * judgments. Its types live in the sub-packages {@code agent}, {@code run}, {@code design},
 * {@code readiness}, {@code memory} and {@code improvement}; this package holds none of its own.
 *
 * <p>Nothing here may depend on a cloud, database or broker SDK, on Spring Boot, Spring AI or
 * Embabel, or on an adapter or the configuration. The agents run on Embabel in the adapters, which
 * read and write these records. {@code ArchitectureTest} enforces the boundary, which is what keeps
 * the same unit and Cucumber suites running unchanged against every backend, and in memory.
 *
 * <p>Each sub-package is a Spring Modulith application module: its package-info carries
 * {@code @ApplicationModule}, the only Spring import in the domain, which names the module and the
 * modules it may depend on. {@code DomainModulesTest} holds those declarations to the compiled
 * classes and draws them in {@code docs/domain-modules.md}.
 */
package com.davidparry.factory.domain;
