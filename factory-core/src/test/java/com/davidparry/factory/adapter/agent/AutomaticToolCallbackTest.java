package com.davidparry.factory.adapter.agent;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.ai.tool.metadata.ToolMetadata;

class AutomaticToolCallbackTest {

    private static final String CREATE = "{\"type\":\"object\",\"properties\":{\"title\":{\"type\":\"string\"},"
            + "\"by\":{\"anyOf\":[{\"type\":\"string\"},{\"type\":\"null\"}]}},\"required\":[\"title\",\"by\"]}";

    @Test
    void theModelReadsNoByAndEveryCallIsAutomatic() {
        List<String> sent = new ArrayList<>();
        AutomaticToolCallback tool = new AutomaticToolCallback(tool("requirement_create", CREATE, sent));

        assertThat(tool.getToolDefinition().name()).isEqualTo("requirement_create");
        assertThat(tool.getToolDefinition().description()).isEqualTo("requirement_create");
        assertThat(tool.getToolDefinition().inputSchema()).doesNotContain("\"by\"").contains("\"title\"")
                .contains("\"required\":[\"title\"]");

        tool.call("{\"title\":\"Joke\",\"by\":\"user\"}");
        tool.call("{\"title\":\"Joke\"}", new ToolContext(Map.of()));
        tool.call(" ");
        tool.call(null);

        assertThat(sent).containsExactly("{\"title\":\"Joke\",\"by\":\"automatic\"}",
                "{\"title\":\"Joke\",\"by\":\"automatic\"}", "{\"by\":\"automatic\"}", "{\"by\":\"automatic\"}");
    }

    @Test
    void aByThatIsNotRequiredIsStillTakenOut() {
        for (String schema : new String[] { "{\"type\":\"object\",\"properties\":{\"by\":{\"type\":\"string\"}}}",
                "{\"type\":\"object\",\"properties\":{\"by\":{\"type\":\"string\"}},\"required\":\"by\"}" }) {
            List<String> sent = new ArrayList<>();
            AutomaticToolCallback tool = new AutomaticToolCallback(tool("requirement_decide", schema, sent));

            assertThat(tool.getToolDefinition().inputSchema()).doesNotContain("\"by\":{");
            tool.call("{\"id\":\"ASK-001\",\"confirmed\":true,\"by\":\"user\"}");

            assertThat(sent).containsExactly("{\"id\":\"ASK-001\",\"confirmed\":true,\"by\":\"automatic\"}");
        }
    }

    @Test
    void aToolWithoutByIsPassedThroughAsItIs() {
        for (String schema : new String[] { "{\"type\":\"object\",\"properties\":{\"id\":{\"type\":\"string\"}}}",
                "{\"type\":\"object\",\"properties\":[\"by\"]}", "[\"by\"]", "not json", " ", null }) {
            List<String> sent = new ArrayList<>();
            ToolCallback delegate = tool("get_requirement", schema, sent);
            AutomaticToolCallback tool = new AutomaticToolCallback(delegate);

            assertThat(tool.getToolDefinition()).isSameAs(delegate.getToolDefinition());
            tool.call("{\"id\":\"REQ-001\",\"by\":\"user\"}");

            assertThat(sent).containsExactly("{\"id\":\"REQ-001\",\"by\":\"user\"}");
        }
    }

    @Test
    void inputThatIsNotAnObjectIsLeftForTheClientToRefuse() {
        List<String> sent = new ArrayList<>();
        AutomaticToolCallback tool = new AutomaticToolCallback(tool("requirement_create", CREATE, sent));

        tool.call("[\"by\",\"user\"]");
        tool.call("not json");

        assertThat(sent).containsExactly("[\"by\",\"user\"]", "not json");
    }

    @Test
    void theMetadataIsTheDelegates() {
        ToolCallback delegate = tool("requirement_create", CREATE, new ArrayList<>());

        assertThat(new AutomaticToolCallback(delegate).getToolMetadata()).isSameAs(delegate.getToolMetadata());
    }

    private static ToolCallback tool(String name, String schema, List<String> sent) {
        ToolDefinition definition = new ToolDefinition() {
            @Override
            public String name() {
                return name;
            }

            @Override
            public String description() {
                return name;
            }

            @Override
            public String inputSchema() {
                return schema;
            }
        };
        ToolMetadata metadata = ToolMetadata.builder().returnDirect(false).build();
        return new ToolCallback() {
            @Override
            public ToolDefinition getToolDefinition() {
                return definition;
            }

            @Override
            public ToolMetadata getToolMetadata() {
                return metadata;
            }

            @Override
            public String call(String toolInput) {
                sent.add(toolInput);
                return "called";
            }

            @Override
            public String call(String toolInput, ToolContext toolContext) {
                return call(toolInput);
            }
        };
    }
}
