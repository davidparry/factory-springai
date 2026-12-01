package com.davidparry.factory.domain.design;

import java.io.InputStream;
import java.time.Clock;
import java.util.List;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.domain.agent.StepFailureException;
import com.davidparry.factory.domain.memory.BoardView;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.testsupport.JsonFixtures;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DesignGoldenTest {

    private final DesignGuard guard = new DesignGuard();

    @Test
    void eachFixtureIsAcceptedOrRejectedAsItSays() throws Exception {
        for (String resource : List.of("golden/design/cites-ac.json", "golden/design/unknown-id.json")) {
            try (InputStream in = getClass().getClassLoader().getResourceAsStream(resource)) {
                JsonNode node = JsonFixtures.MAPPER.readTree(in);
                ComponentDraft draft = JsonFixtures.MAPPER.treeToValue(node.get("draft"), ComponentDraft.class);
                BoardView board = board(node.path("requirements").asString());
                if (node.path("accepted").asBoolean()) {
                    assertThat(this.guard.verify(draft, board).names()).as(node.path("name").asString()).isNotEmpty();
                }
                else {
                    assertThatThrownBy(() -> this.guard.verify(draft, board)).as(node.path("name").asString())
                            .isInstanceOf(StepFailureException.class);
                }
            }
        }
    }

    private static BoardView board(String requirements) {
        MemoryStore store = new InMemoryMemoryStore(Clock.systemUTC());
        WorkId work = new WorkId("design-golden");
        store.append(work, 0, Producer.source("requirements-fetcher"),
                List.of(new NewEntry(MemoryId.REQUIREMENTS, "String", requirements)));
        return new BoardView(store, JsonFixtures.codec(), work);
    }
}
