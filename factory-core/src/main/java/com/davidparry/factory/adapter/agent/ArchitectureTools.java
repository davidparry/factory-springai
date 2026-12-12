package com.davidparry.factory.adapter.agent;

import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

import com.davidparry.factory.domain.agent.ToolId;
import com.davidparry.factory.domain.memory.BoardView;
import com.davidparry.factory.domain.memory.MemoryCodec;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.WorkId;

/**
 * One area of a repository the survey indexed. A pack opts in by listing {@code architecture-area}.
 * The result is the stored brief when that area's files are unchanged, and a fresh excerpt when
 * they are not. The excerpt is capped so a monolith is read one area at a time.
 */
public final class ArchitectureTools {

    public static final ToolId ID = new ToolId("architecture-area");

    private final CheckoutSessions checkouts;

    private final MemoryStore memory;

    private final MemoryCodec codec;

    public ArchitectureTools(CheckoutSessions checkouts, MemoryStore memory, MemoryCodec codec) {
        this.checkouts = checkouts;
        this.memory = memory;
        this.codec = codec;
    }

    @Tool(name = "architecture_area", description = "Read one area of a repository the architecture survey indexed. "
            + "Pass the repository URL and the area id from the architecture picture. "
            + "A large repository is read one area at a time.")
    public String architecture_area(
            @ToolParam(description = "The repository URL, such as https://github.com/owner/name") String url,
            @ToolParam(description = "The area id from the architecture picture, such as billing or src/billing") String areaId,
            ToolContext context) {
        if (context == null || !(context.getContext().get(BoardTools.WORK_KEY) instanceof String work)) {
            return "The architecture is not available to this call.";
        }
        return this.checkouts.architectureArea(new BoardView(this.memory, this.codec, new WorkId(work)), url, areaId);
    }
}
