/**
 * Task-specific agents and what runs them: packs and specs, sessions and budgets, the context
 * planner that fits memory into a prompt, and the step runner that retries failed attempts. Policy
 * lives in a pack directory under {@code classpath:agents/}; {@link Agent} is the connector that
 * prepares input, draws memory, calls the model, parses, verifies and writes back.
 */
@ApplicationModule(id = "agent", displayName = "Agents", allowedDependencies = { "longterm", "memory", "model" })
package com.davidparry.factory.domain.agent;

import org.springframework.modulith.ApplicationModule;
