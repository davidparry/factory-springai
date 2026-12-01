package com.davidparry.factory.adapter.agent;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

import com.davidparry.factory.domain.agent.ToolId;
import com.davidparry.factory.domain.memory.MemoryEntry;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.WorkId;

/**
 * Read-only board access for an agent whose prompt left an entry out, modelled on Embabel's
 * {@code BlackboardTools}. A pack opts in by listing the {@code board} tool.
 *
 * <p>Each call is scoped by its tool context to the calling run's work and to the slices the
 * agent's pack reads. Hidden entries stay hidden, and results pass through the tool-result cap
 * like any other tool's, so they count against the context budget.
 */
public final class BoardTools {

    public static final ToolId ID = new ToolId("board");

    static final String WORK_KEY = "factory.work";

    static final String SLICES_KEY = "factory.readable-slices";

    private final MemoryStore memory;

    public BoardTools(MemoryStore memory) {
        this.memory = Objects.requireNonNull(memory, "memory");
    }

    @Tool(description = "Return the newest entry of one memory slice this agent reads, such as requirements or decisions.")
    public String boardLast(@ToolParam(description = "The slice name, for example requirements") String slice,
            ToolContext context) {
        Scope scope = Scope.of(context);
        if (scope == null) {
            return "The board is not available to this call.";
        }
        Optional<MemoryId> id = scope.readable(slice);
        if (id.isEmpty()) {
            return "Slice '%s' is not readable here; readable slices are %s.".formatted(clip(slice), scope.slices());
        }
        return this.memory.latest(scope.work(), id.get())
                .map(BoardTools::render)
                .orElse("Slice '%s' has no entry yet.".formatted(id.get().value()));
    }

    @Tool(description = "Return the board entry with this number, as listed in the omitted-memory note: e12 is number 12.")
    public String boardGet(@ToolParam(description = "The entry number") long sequence, ToolContext context) {
        Scope scope = Scope.of(context);
        if (scope == null) {
            return "The board is not available to this call.";
        }
        return this.memory.history(scope.work()).stream()
                .filter(entry -> entry.sequence() == sequence && !entry.hidden())
                .filter(entry -> scope.slices().contains(entry.slice().value()))
                .findFirst()
                .map(BoardTools::render)
                .orElse("There is no readable entry e%d.".formatted(sequence));
    }

    static String render(MemoryEntry entry) {
        return "e%d in %s:\n%s".formatted(entry.sequence(), entry.slice().value(), entry.payload().strip());
    }

    private static String clip(String text) {
        String value = String.valueOf(text);
        return value.length() > 40 ? value.substring(0, 40) : value;
    }

    /** The tool context the agent sets on every request that carries tools. */
    static Map<String, Object> context(WorkId work, List<MemoryId> readable) {
        return Map.of(WORK_KEY, work.value(), SLICES_KEY,
                String.join(",", readable.stream().map(MemoryId::value).toList()));
    }

    private record Scope(WorkId work, List<String> slices) {

        static Scope of(ToolContext context) {
            if (context == null || !(context.getContext().get(WORK_KEY) instanceof String work)) {
                return null;
            }
            Object slices = context.getContext().get(SLICES_KEY);
            List<String> readable = slices instanceof String csv && !csv.isBlank()
                    ? Arrays.stream(csv.split(",")).map(String::trim).toList() : List.of();
            return new Scope(new WorkId(work), readable);
        }

        Optional<MemoryId> readable(String slice) {
            if (slice == null || !this.slices.contains(slice.trim())) {
                return Optional.empty();
            }
            return Optional.of(new MemoryId(slice.trim()));
        }
    }
}
