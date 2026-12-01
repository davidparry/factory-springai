package com.davidparry.factory.adapter.llm;

import java.util.Optional;

/**
 * The model providers an agent can run on: OpenAI, Anthropic and Ollama, whose support core brings,
 * and ModelJars, whose support is in the {@code modeljars} module. A provider whose support is in a
 * module of its own names that module, so a build without it says how to package it.
 *
 * <p>Core's providers and every packaged module's are on the classpath simultaneously, which is the
 * point: different agents may run on different providers. The domain never sees this type: it sees
 * an agent's {@code ModelRole}, and a pack's provider only as text.
 */
public enum ModelProvider {

    /** Also covers any OpenAI-compatible endpoint reached through {@code spring.ai.openai.base-url}. */
    OPENAI(null),

    /** Claude, through the Anthropic API. */
    ANTHROPIC(null),

    /** A locally hosted model served by Ollama. */
    OLLAMA(null),

    /** A model run inside this JVM by ModelJars, named by the Maven coordinate of its marker JAR. */
    MODELJARS("modeljars");

    private final String module;

    ModelProvider(String module) {
        this.module = module;
    }

    /** The module that brings this provider's support, the one {@code -Dwith-<name>} packages; empty when core does. */
    public Optional<String> module() {
        return Optional.ofNullable(this.module);
    }
}
