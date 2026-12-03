package com.davidparry.factory.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * {@code factory.context}: what a step's tools may put in front of its model. Embabel's tool loop
 * caps the rounds of one call ({@code embabel.agent.platform.toolloop.max-iterations}); these cap
 * each tool within a try and the size of what one call returns.
 *
 * @param toolResultMaxTokens a tool result is cut to about this many tokens before the model sees it
 * @param maxCallsPerTool calls one try may make to one tool; the next one fails the try
 */
@ConfigurationProperties("factory.context")
public record ContextProperties(Integer toolResultMaxTokens, Integer maxCallsPerTool) {

    static final int TOOL_RESULT_MAX_TOKENS = 1000;

    static final int MAX_CALLS_PER_TOOL = 5;

    public ContextProperties {
        toolResultMaxTokens = toolResultMaxTokens == null ? TOOL_RESULT_MAX_TOKENS : toolResultMaxTokens;
        maxCallsPerTool = maxCallsPerTool == null ? MAX_CALLS_PER_TOOL : maxCallsPerTool;
    }
}
