package com.davidparry.factory.adapter.agent;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

import com.davidparry.factory.domain.agent.ToolId;
import com.davidparry.factory.domain.longterm.LongTermMemory;
import com.davidparry.factory.domain.longterm.LongTermReference;
import com.davidparry.factory.domain.longterm.Proposition;
import com.davidparry.factory.domain.memory.ContextId;

/**
 * Long-term memory search for an agent whose pack sets {@code long-term.search-tool}, the second
 * of DICE's two read tiers. The scope, meaning the run's contexts and the pack's types and
 * confidence floor, comes from the tool context the agent sets, so the model can only narrow it
 * with the words it searches for. Results pass through the tool-result cap like any other tool's.
 */
public final class MemorySearchTools {

    public static final ToolId ID = new ToolId("memory");

    static final String SCOPE_KEY = "factory.long-term";

    static final int TEXT_LIMIT = 200;

    private final LongTermMemory memory;

    public MemorySearchTools(LongTermMemory memory) {
        this.memory = Objects.requireNonNull(memory, "memory");
    }

    @Tool(description = "Search this product's long-term memory: answers people gave on earlier requirements "
            + "and decisions made about them. Give a few words to look for.")
    public String memorySearch(@ToolParam(description = "Words to look for, for example retention period") String text,
            ToolContext context) {
        Scope scope = Scope.of(context);
        if (scope == null || scope.contexts().isEmpty()) {
            return "Long-term memory is not available to this call.";
        }
        String topic = scope.reference().topic();
        String query = text == null || text.isBlank() ? topic : clip(text.strip());
        List<Proposition> found = this.memory.search(scope.reference(), scope.contexts(), query);
        if (found.isEmpty()) {
            return "Nothing in long-term memory on %s matches '%s'.".formatted(topic, query);
        }
        StringBuilder result = new StringBuilder("Long-term memory on ").append(topic).append(':');
        for (Proposition proposition : found) {
            result.append(String.format(Locale.ROOT, "\n- p%s (%s, confidence %.2f): %s", proposition.id(),
                    proposition.type().name().toLowerCase(Locale.ROOT),
                    this.memory.effectiveConfidence(proposition), proposition.text().strip()));
        }
        return result.toString();
    }

    private static String clip(String text) {
        return text.length() > TEXT_LIMIT ? text.substring(0, TEXT_LIMIT) : text;
    }

    /** The tool context an agent with this tool sets on every request. */
    static Map<String, Object> context(List<ContextId> contexts, LongTermReference reference) {
        return Map.of(SCOPE_KEY, new Scope(List.copyOf(contexts), reference));
    }

    record Scope(List<ContextId> contexts, LongTermReference reference) {

        static Scope of(ToolContext context) {
            return context != null && context.getContext().get(SCOPE_KEY) instanceof Scope scope ? scope : null;
        }
    }
}
