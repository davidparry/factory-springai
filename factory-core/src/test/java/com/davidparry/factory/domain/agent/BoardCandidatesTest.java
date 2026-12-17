package com.davidparry.factory.domain.agent;

import java.time.Clock;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.domain.memory.CompactSettings;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryRead;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.ReadOrder;
import com.davidparry.factory.domain.memory.ReadPriority;
import com.davidparry.factory.domain.memory.SessionProjector;
import com.davidparry.factory.domain.memory.SessionView;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.model.TokenEstimator;
import com.davidparry.factory.testsupport.JsonFixtures;

import static org.assertj.core.api.Assertions.assertThat;

class BoardCandidatesTest {

    private static final WorkId WORK = new WorkId("w");

    /** One token per character keeps the arithmetic in these tests readable. */
    private static final TokenEstimator CHARS = String::length;

    private final InMemoryMemoryStore memory = new InMemoryMemoryStore(Clock.systemUTC());

    private final SessionView board = new SessionView(this.memory, JsonFixtures.codec());

    /**
     * Reads come in pack order and each read's entries in its order; every candidate is the work's
     * own current board memory, and a board read through no projection is at generation 0.
     */
    @Test
    void eachReadOffersItsEntriesInItsOrderAsTheWorksOwnBoardMemory() {
        post(MemoryId.PRIOR_QA, "Q: scope? A: billing only");
        post(MemoryId.DECISIONS, "first verdict");
        post(MemoryId.PRIOR_QA, "  Q: currency? A: EUR\n");
        post(MemoryId.DECISIONS, "second verdict");
        post(MemoryId.PRIOR_QA, "   ");

        CandidateOffer offer = new BoardCandidates().offer(query(MemoryRead.latest(MemoryId.DECISIONS),
                MemoryRead.all(MemoryId.PRIOR_QA).withOrder(ReadOrder.OLDEST_FIRST)));

        assertThat(offer.candidates()).extracting(offered -> offered.candidate().id())
                .as("the blank answer is not offered").containsExactly("e4", "e1", "e3");
        assertThat(offer.candidates()).extracting(OfferedCandidate::traits).containsOnly(CandidateTraits.board());
        assertThat(offer.candidates().get(2).candidate()).isEqualTo(new ContextCandidate("e3", "prior-qa",
                "Q: currency? A: EUR", ReadPriority.PREFERRED, 3, "Q: currency? A: EUR".length() + 2));
        assertThat(offer.generation()).isZero();
    }

    @Test
    void aNewestFirstReadOffersTheNewestEntryFirst() {
        post(MemoryId.PRIOR_QA, "Q: scope? A: billing only");
        post(MemoryId.PRIOR_QA, "Q: currency? A: EUR");

        assertThat(new BoardCandidates().offer(query(MemoryRead.all(MemoryId.PRIOR_QA))).candidates())
                .extracting(offered -> offered.candidate().id()).containsExactly("e2", "e1");
    }

    /** A slice read through its newest projection is offered at that projection's board sequence. */
    @Test
    void aProjectedSliceIsOfferedAtTheGenerationOfItsProjection() {
        post(MemoryId.PRIOR_QA, "Q: currency? A: EUR");
        post(MemoryId.PRIOR_QA, "Q: scope? A: billing only");
        post(MemoryId.PRIOR_QA, "Q: currency? A: USD");
        new SessionProjector(this.memory, JsonFixtures.codec(), text -> text.startsWith("Q:") ? 100 : 1,
                new CompactSettings(List.of(MemoryId.PRIOR_QA), 20, 20)).compact(WORK);
        post(MemoryId.PRIOR_QA, "Q: region? A: eu-west-1");
        post(MemoryId.DECISIONS, "READY");

        CandidateOffer offer = new BoardCandidates().offer(query(MemoryRead.all(MemoryId.PRIOR_QA),
                MemoryRead.all(MemoryId.DECISIONS)));

        assertThat(offer.candidates()).extracting(offered -> offered.candidate().id())
                .containsExactly("e5", "e4", "e3", "e2", "e6");
        assertThat(offer.generation()).as("an unprojected read after it keeps the projection's generation")
                .isEqualTo(4);
    }

    @Test
    void theBoardKeepsItsRepeatsSinceTwoEntriesAreTwoRecords() {
        assertThat(new BoardCandidates().keepsRepeats()).isTrue();
    }

    private MemoryQuery query(MemoryRead... reads) {
        AgentSpec<String, String> spec = AgentSpec.of(new AgentId("probe"), String.class, String.class)
                .modelRole(ModelRole.DECISION)
                .systemPrompt("You read the board.")
                .reads(reads)
                .userMessage(input -> input)
                .build();
        return new MemoryQuery(spec, "task", WORK, this.memory.head(WORK), List.of(), this.board, CHARS);
    }

    private void post(MemoryId slice, String text) {
        this.memory.append(WORK, this.memory.head(WORK), Producer.source("requirements-fetcher"),
                List.of(new NewEntry(slice, "String", text)));
    }
}
