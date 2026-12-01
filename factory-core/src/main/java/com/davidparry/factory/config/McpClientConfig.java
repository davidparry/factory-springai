package com.davidparry.factory.config;

import org.springframework.ai.mcp.ToolContextToMcpMetaConverter;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.davidparry.factory.adapter.agent.FactoryMcpMetaConverter;

/**
 * The factory's MCP meta converter, and the check that it is the only one the client will use.
 */
@Configuration(proxyBeanMethods = false)
public class McpClientConfig {

    @Bean
    FactoryMcpMetaConverter factoryMcpMetaConverter() {
        return new FactoryMcpMetaConverter();
    }

    @Bean
    McpMetaStartupCheck mcpMetaStartupCheck(ObjectProvider<ToolContextToMcpMetaConverter> converters) {
        return new McpMetaStartupCheck(converters);
    }
}
