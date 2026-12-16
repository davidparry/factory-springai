package com.davidparry.factory.adapter.agent;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;

class CompactToolCallbackTest {

    @Test
    void theSchemaLosesItsDescriptionsAndBoilerplate() {
        CompactToolCallback compact = new CompactToolCallback(tool("requirement_ask", "Asks a question. More detail.",
                "{\"$schema\":\"https://json-schema.org/draft/2020-12/schema\",\"type\":\"object\","
                        + "\"properties\":{\"request\":{\"type\":\"string\",\"description\":\"The words.\"},"
                        + "\"file\":{\"anyOf\":[{\"type\":\"string\"},{\"type\":\"null\"}],\"default\":null,"
                        + "\"description\":\"Where.\"}},\"required\":[\"request\"]}"));

        ToolDefinition definition = compact.getToolDefinition();

        assertThat(definition.name()).isEqualTo("requirement_ask");
        assertThat(definition.description()).isEqualTo("Asks a question.");
        assertThat(definition.inputSchema()).doesNotContain("description").doesNotContain("$schema")
                .doesNotContain("default").contains("\"request\"").contains("\"required\"").contains("anyOf");
    }

    @Test
    void anArgumentOrADefinitionNamedLikeAKeywordIsKept() {
        CompactToolCallback compact = new CompactToolCallback(tool("requirement_create", "Creates one.",
                "{\"type\":\"object\",\"properties\":{\"title\":{\"type\":\"string\",\"description\":\"Its title.\"},"
                        + "\"description\":{\"type\":\"string\",\"title\":\"Description\"},"
                        + "\"story\":{\"type\":\"string\",\"default\":null}},\"required\":[\"title\",\"story\"],"
                        + "\"$defs\":{\"default\":{\"type\":\"string\",\"examples\":[\"x\"]}}}"));

        assertThat(compact.getToolDefinition().inputSchema()).isEqualTo("{\"type\":\"object\",\"properties\":"
                + "{\"title\":{\"type\":\"string\"},\"description\":{\"type\":\"string\"},\"story\":{\"type\":\"string\"}},"
                + "\"required\":[\"title\",\"story\"],\"$defs\":{\"default\":{\"type\":\"string\"}}}");
    }

    @Test
    void anUnparseableSchemaIsKeptAsItWas() {
        CompactToolCallback compact = new CompactToolCallback(tool("list_requirements", "Lists.", "not json"));

        assertThat(compact.getToolDefinition().inputSchema()).isEqualTo("not json");
    }

    @Test
    void theCallAndTheMetadataAreTheDelegates() {
        ToolCallback delegate = tool("validate_spec", "Checks.", "{}");
        CompactToolCallback compact = new CompactToolCallback(delegate);

        assertThat(compact.call("{\"a\":1}")).isEqualTo("called:{\"a\":1}");
        assertThat(compact.call("{\"a\":2}", new ToolContext(Map.of()))).isEqualTo("called:{\"a\":2}");
        assertThat(compact.getToolMetadata()).isEqualTo(delegate.getToolMetadata());
    }

    @Test
    void aToolWithoutADescriptionIsDescribedByItsNameAndALongSentenceIsCut() {
        for (String missing : new String[] { null, " " }) {
            CompactToolCallback compact = new CompactToolCallback(raw("requirementAsk", missing, "{}"));

            assertThat(compact.getToolDefinition().description()).isEqualTo("requirement ask");
        }
        String sentence = "Lists " + "every requirement ".repeat(20) + "in the catalog. More detail.";
        CompactToolCallback compact = new CompactToolCallback(tool("list_requirements", sentence, "{}"));

        assertThat(compact.getToolDefinition().description()).hasSize(200).startsWith("Lists every requirement");
    }

    @Test
    void aToolWithoutASchemaIsRefusedAsSpringAiRefusesOne() {
        for (String missing : new String[] { null, " " }) {
            assertThatThrownBy(() -> new CompactToolCallback(raw("list_requirements", "Lists.", missing)))
                    .isInstanceOf(RuntimeException.class);
        }
    }

    /** A tool whose definition is the server's as it came, without the builder's defaults. */
    private static ToolCallback raw(String name, String description, String schema) {
        ToolDefinition definition = new ToolDefinition() {
            @Override
            public String name() {
                return name;
            }

            @Override
            public String description() {
                return description;
            }

            @Override
            public String inputSchema() {
                return schema;
            }
        };
        return new ToolCallback() {
            @Override
            public ToolDefinition getToolDefinition() {
                return definition;
            }

            @Override
            public String call(String toolInput) {
                return toolInput;
            }
        };
    }

    private static ToolCallback tool(String name, String description, String schema) {
        return new ToolCallback() {
            @Override
            public ToolDefinition getToolDefinition() {
                return ToolDefinition.builder().name(name).description(description).inputSchema(schema).build();
            }

            @Override
            public String call(String toolInput) {
                return "called:" + toolInput;
            }

            @Override
            public String call(String toolInput, ToolContext toolContext) {
                return call(toolInput);
            }
        };
    }
}
