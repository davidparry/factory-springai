package com.davidparry.factory.config;

import org.springframework.ai.mcp.ToolContextToMcpMetaConverter;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.SmartInitializingSingleton;

import com.davidparry.factory.adapter.agent.FactoryMcpMetaConverter;

/**
 * Fails startup when the MCP client is on the classpath and the registered converter is not
 * {@link FactoryMcpMetaConverter}. A stock callback would otherwise send an empty {@code _meta},
 * or every tool-context entry, including the work id.
 */
final class McpMetaStartupCheck implements SmartInitializingSingleton {

    private final ObjectProvider<ToolContextToMcpMetaConverter> converters;

    McpMetaStartupCheck(ObjectProvider<ToolContextToMcpMetaConverter> converters) {
        this.converters = converters;
    }

    @Override
    public void afterSingletonsInstantiated() {
        require(this.converters.getIfUnique());
    }

    static void require(ToolContextToMcpMetaConverter converter) {
        if (!(converter instanceof FactoryMcpMetaConverter)) {
            throw new IllegalStateException(
                    "MCP client is on the classpath but the registered ToolContextToMcpMetaConverter is not the factory converter, so a tool call could send an empty _meta");
        }
    }
}
