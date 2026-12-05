package com.davidparry.factory.adapter.agent;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;

import com.davidparry.factory.adapter.llm.JTokkitTokenEstimator;
import com.davidparry.factory.domain.model.TokenEstimator;

import static org.assertj.core.api.Assertions.assertThat;

class CappedToolCallbackTest {

    private final TokenEstimator estimator = new JTokkitTokenEstimator();

    @Test
    void aResultWithinTheCapPassesThroughUnchanged() {
        CappedToolCallback capped = new CappedToolCallback(tool("short answer"), this.estimator, 100);

        assertThat(capped.call("{}")).isEqualTo("short answer");
        assertThat(capped.call("{}", new ToolContext(java.util.Map.of()))).isEqualTo("short answer");
        assertThat(capped.getToolDefinition().name()).isEqualTo("lookup");
    }

    @Test
    void aLargerResultIsCutToTheCapAndSaysSo() {
        String large = "requirement text ".repeat(2000);
        CappedToolCallback capped = new CappedToolCallback(tool(large), this.estimator, 50);

        String result = capped.call("{}");

        assertThat(result).startsWith("requirement text").contains("[Tool result cut to 50 of about");
        String kept = result.substring(0, result.indexOf("\n[Tool result cut"));
        assertThat(this.estimator.estimate(kept)).isLessThanOrEqualTo(50);
    }

    @Test
    void aResultNoPrefixOfWhichFitsIsCutToNothing() {
        CappedToolCallback capped = new CappedToolCallback(tool("a result of any length"), text -> 100, 10);

        assertThat(capped.call("{}")).isEqualTo("\n[Tool result cut to 10 of about 100 tokens.]");
    }

    @Test
    void aNullResultStaysNull() {
        assertThat(new CappedToolCallback(tool(null), this.estimator, 10).call("{}")).isNull();
    }

    private static ToolCallback tool(String result) {
        return new ToolCallback() {
            @Override
            public ToolDefinition getToolDefinition() {
                return ToolDefinition.builder().name("lookup").description("Look up").inputSchema("{}").build();
            }

            @Override
            public String call(String toolInput) {
                return result;
            }
        };
    }
}
