package com.davidparry.factory.adapter.llm;

/**
 * What an Anthropic model caches of a call: nothing, the tools and the system prompt, or the whole
 * conversation, which suits an agent that calls tools and sends a growing conversation again and
 * again. Other providers cache by themselves and take no setting.
 */
public enum PromptCache {

    OFF, SYSTEM, CONVERSATION
}
