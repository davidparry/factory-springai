package com.davidparry.factory.domain.model;

/**
 * How a model reasons before it answers. Reasoning tokens count against the call's output limit,
 * so this decides how much of {@code max-tokens} is left for the answer itself.
 */
public enum Thinking {

    /** Answers directly. */
    NONE,

    /** Thinks only when the request asks it to, as Ollama's {@code think} flag controls. */
    OPTIONAL,

    /** Decides per request how much to think and cannot be switched off; the effort setting steers it. */
    ADAPTIVE,

    /** Always reasons before answering. */
    ALWAYS
}
