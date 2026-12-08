package com.davidparry.factory.adapter.agent;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.ai.tool.metadata.ToolMetadata;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PrefixedToolCallbackTest {

    @Test
    void theNameNamesTheRepositoryAndTheCallIsDelegated() {
        ToolCallback delegate = mock(ToolCallback.class);
        ToolMetadata metadata = mock(ToolMetadata.class);
        when(delegate.getToolDefinition()).thenReturn(ToolDefinition.builder().name("list_requirements")
                .description("List the catalog.").inputSchema("{}").build());
        when(delegate.getToolMetadata()).thenReturn(metadata);
        when(delegate.call(org.mockito.ArgumentMatchers.eq("{}"), org.mockito.ArgumentMatchers.any())).thenReturn("[]");
        when(delegate.call("{}")).thenReturn("[]");
        PrefixedToolCallback tool = new PrefixedToolCallback("petstore-factory", delegate);
        ToolContext context = mock(ToolContext.class);

        assertThat(tool.getToolDefinition().name()).isEqualTo("petstore-factory_list_requirements");
        assertThat(tool.getToolDefinition().description()).contains("Repository petstore-factory.");
        assertThat(tool.getToolMetadata()).isSameAs(metadata);
        assertThat(tool.call("{}", context)).isEqualTo("[]");
        assertThat(tool.call("{}")).isEqualTo("[]");
        verify(delegate).call("{}", context);
        verify(delegate).call("{}");
    }
}
