package com.davidparry.factory.adapter.agent;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.davidparry.factory.domain.agent.ToolId;

/**
 * Resolves tool ids to the objects of the {@link NamedTool} beans the rest of the application
 * contributes.
 *
 * <p>An agent opts in to a tool by listing its id under {@code tools:} in its pack. An id that no
 * bean binds, or that two beans bind, fails at startup rather than mid-request.
 */
@Component
public class MappingToolBinder implements ToolBinder {

    private final Map<ToolId, Object> bindings;

    public MappingToolBinder(List<NamedTool> tools) {
        Map<ToolId, Object> map = new LinkedHashMap<>();
        for (NamedTool tool : tools) {
            Object previous = map.put(tool.id(), tool.callback());
            if (previous != null) {
                throw new IllegalStateException("Tool '%s' is bound more than once".formatted(tool.id()));
            }
        }
        this.bindings = Map.copyOf(map);
    }

    @Override
    public List<Object> bind(List<ToolId> requested) {
        List<Object> resolved = new ArrayList<>(requested.size());
        for (ToolId id : requested) {
            Object callback = this.bindings.get(id);
            if (callback == null) {
                throw new IllegalStateException(
                        "No tool bound as '%s'; available tools are %s".formatted(id, this.bindings.keySet()));
            }
            resolved.add(callback);
        }
        return List.copyOf(resolved);
    }
}
