package com.davidparry.factory.domain.longterm;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.adapter.memory.JsonMemoryCodec;
import com.davidparry.factory.domain.memory.BoardView;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.testsupport.JsonFixtures;

import static org.assertj.core.api.Assertions.assertThat;

class AnswerProposerTest {

    private static final WorkId WORK = new WorkId("REQ-3");

    private final InMemoryMemoryStore memory = new InMemoryMemoryStore(Clock.systemUTC());

    private final JsonMemoryCodec codec = JsonFixtures.codec();

    @Test
    void onlyAPersonsAnswerWithTextBecomesAProposition() {
        answer(Producer.human(), "Q: currency? A: EUR");
        answer(Producer.human(), "   ");
        answer(Producer.agent("clarification"), "Q: scope? A: billing");

        List<Proposition> proposed = new AnswerProposer(LongTermSettings.defaults())
                .propose(new BoardView(this.memory, this.codec, WORK), new ContextId("product:billing"), Instant.EPOCH);

        assertThat(proposed).singleElement().satisfies(answer -> {
            assertThat(answer.text()).isEqualTo("Q: currency? A: EUR");
            assertThat(answer.authority()).as("an answer settles its question and is not a policy")
                    .isEqualTo(Authority.HUMAN_ANSWER);
        });
    }

    private void answer(Producer producer, String text) {
        this.memory.append(WORK, this.memory.head(WORK), producer,
                List.of(new NewEntry(MemoryId.PRIOR_QA, "String", text)));
    }
}
