package com.davidparry.factory.config;

import org.junit.jupiter.api.Test;
import org.springframework.ai.mcp.ToolContextToMcpMetaConverter;

import com.davidparry.factory.adapter.agent.FactoryMcpMetaConverter;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class McpMetaStartupCheckTest {

    @Test
    void theFactoryConverterIsAccepted() {
        assertThatCode(() -> McpMetaStartupCheck.require(new FactoryMcpMetaConverter())).doesNotThrowAnyException();
    }

    @Test
    void aMissingConverterFailsStartup() {
        assertThatThrownBy(() -> McpMetaStartupCheck.require(null)).isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("empty _meta");
    }

    @Test
    void theStockConverterFailsStartup() {
        ToolContextToMcpMetaConverter stock = ToolContextToMcpMetaConverter.defaultConverter();

        assertThatThrownBy(() -> McpMetaStartupCheck.require(stock)).isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("factory converter");
    }
}
