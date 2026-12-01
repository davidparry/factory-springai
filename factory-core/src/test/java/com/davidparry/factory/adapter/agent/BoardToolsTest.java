package com.davidparry.factory.adapter.agent;

import java.time.Clock;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.model.ToolContext;

import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;

import static org.assertj.core.api.Assertions.assertThat;

class BoardToolsTest {

    private static final WorkId WORK = new WorkId("work-1");

    private final InMemoryMemoryStore memory = new InMemoryMemoryStore(Clock.systemUTC());

    private final BoardTools tools = new BoardTools(this.memory);

    private final ToolContext context = new ToolContext(
            BoardTools.context(WORK, List.of(MemoryId.REQUIREMENTS, MemoryId.PRIOR_QA)));

    @Test
    void boardLastReturnsTheNewestEntryOfAReadableSlice() {
        post(MemoryId.PRIOR_QA, "Q: scope? A: billing");
        post(MemoryId.PRIOR_QA, "Q: currency? A: EUR");

        assertThat(this.tools.boardLast("prior-qa", this.context)).isEqualTo("e2 in prior-qa:\nQ: currency? A: EUR");
        assertThat(this.tools.boardLast("requirements", this.context)).isEqualTo("Slice 'requirements' has no entry yet.");
    }

    @Test
    void boardGetReturnsANumberedEntryOfAReadableSlice() {
        post(MemoryId.REQUIREMENTS, "Must do X.");

        assertThat(this.tools.boardGet(1, this.context)).isEqualTo("e1 in requirements:\nMust do X.");
        assertThat(this.tools.boardGet(9, this.context)).isEqualTo("There is no readable entry e9.");
    }

    @Test
    void slicesThePackDoesNotReadStayOutOfReach() {
        post(MemoryId.DECISIONS, "internal verdict");

        assertThat(this.tools.boardLast("decisions", this.context)).startsWith("Slice 'decisions' is not readable here");
        assertThat(this.tools.boardGet(1, this.context)).isEqualTo("There is no readable entry e1.");
    }

    @Test
    void hiddenEntriesStayHidden() {
        post(MemoryId.PRIOR_QA, "withdrawn answer");
        this.memory.hide(WORK, this.memory.head(WORK), 1);

        assertThat(this.tools.boardGet(1, this.context)).isEqualTo("There is no readable entry e1.");
        assertThat(this.tools.boardLast("prior-qa", this.context)).isEqualTo("Slice 'prior-qa' has no entry yet.");
    }

    @Test
    void anotherWorksBoardIsNeverReached() {
        post(MemoryId.REQUIREMENTS, "Must do X.");
        ToolContext other = new ToolContext(BoardTools.context(new WorkId("work-2"), List.of(MemoryId.REQUIREMENTS)));

        assertThat(this.tools.boardGet(1, other)).isEqualTo("There is no readable entry e1.");
    }

    @Test
    void withoutAWorkInTheContextNothingIsRead() {
        post(MemoryId.REQUIREMENTS, "Must do X.");

        assertThat(this.tools.boardLast("requirements", new ToolContext(Map.of())))
                .isEqualTo("The board is not available to this call.");
        assertThat(this.tools.boardGet(1, null)).isEqualTo("The board is not available to this call.");
    }

    private void post(MemoryId slice, String text) {
        this.memory.append(WORK, this.memory.head(WORK), Producer.source("requirements-fetcher"),
                List.of(new NewEntry(slice, "String", text)));
    }
}
