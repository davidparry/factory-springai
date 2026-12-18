/**
 * Cloud-neutral core: workflow rules, verdict post-checks, task-specific agents, the shared board,
 * long-term memory, model limits and the ports the adapters implement. Its types live in the
 * sub-packages {@code agent}, {@code run}, {@code design}, {@code testing}, {@code readiness},
 * {@code memory}, {@code episodic}, {@code model}, {@code longterm} and {@code improvement}; this
 * package holds none of its own.
 *
 * <p>Nothing here may depend on a cloud, database or broker SDK, on Spring Boot or Spring AI, or on
 * an adapter or the configuration. Packs on disk are policy; {@code Agent} is the connector
 * (prepare, memory, call, parse, verify, write back). {@code ArchitectureTest} enforces the
 * boundary, which is what keeps the same unit and Cucumber suites running unchanged against every
 * backend, and in memory.
 *
 * <p>Each sub-package is a Spring Modulith application module: its package-info carries
 * {@code @ApplicationModule}, the only Spring import in the domain, which names the module and the
 * modules it may depend on. {@code DomainModulesTest} holds those declarations to the compiled
 * classes and draws them in {@code docs/domain-modules.md}.
 */
package com.davidparry.factory.domain;
