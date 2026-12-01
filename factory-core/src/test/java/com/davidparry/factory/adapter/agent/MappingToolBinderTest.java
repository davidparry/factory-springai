package com.davidparry.factory.adapter.agent;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.agent.ToolId;
import com.davidparry.factory.testsupport.LookupTool;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

class MappingToolBinderTest {

    @Test
    void resolvesRequestedToolsInSpecOrder() {
        LookupTool lookup = new LookupTool();
        Object other = new Object();
        MappingToolBinder binder = new MappingToolBinder(
                List.of(new NamedTool(new ToolId("lookup"), lookup), new NamedTool(new ToolId("other"), other)));

        assertThat(binder.bind(List.of(new ToolId("other"), new ToolId("lookup")))).containsExactly(other, lookup);
    }

    @Test
    void anEmptyRequestBindsNothing() {
        assertThat(new MappingToolBinder(List.of()).bind(List.of())).isEmpty();
    }

    @Test
    void unknownToolsFailAtCompositionTime() {
        MappingToolBinder binder = new MappingToolBinder(
                List.of(new NamedTool(new ToolId("lookup"), new LookupTool())));

        assertThatIllegalStateException().isThrownBy(() -> binder.bind(List.of(new ToolId("explode"))))
                .withMessageContaining("explode")
                .withMessageContaining("lookup");
    }

    @Test
    void duplicateBindingsFailAtConstruction() {
        LookupTool lookup = new LookupTool();
        assertThatIllegalStateException()
                .isThrownBy(() -> new MappingToolBinder(List.of(new NamedTool(new ToolId("lookup"), lookup),
                        new NamedTool(new ToolId("lookup"), lookup))))
                .withMessageContaining("lookup");
    }
}
