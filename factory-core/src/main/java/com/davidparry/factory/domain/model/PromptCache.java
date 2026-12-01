package com.davidparry.factory.domain.model;

/**
 * What a provider keeps of each prompt for the calls that follow, so they read that part from its
 * cache instead of afresh. Writing a part to the cache costs more than reading it fresh and reading
 * it back far less, so caching pays only when calls repeat a long prefix before the cache expires.
 */
public enum PromptCache {

    OFF,

    /** The tool definitions and the system prompt, which every call of an agent repeats. */
    SYSTEM,

    /** Those and the conversation so far, which a tool loop sends again on every round. */
    CONVERSATION
}
