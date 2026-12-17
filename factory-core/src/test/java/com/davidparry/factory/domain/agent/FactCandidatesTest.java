package com.davidparry.factory.domain.agent;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.adapter.memory.InMemoryPropositionRepository;
import com.davidparry.factory.domain.longterm.KnowledgeType;
import com.davidparry.factory.domain.longterm.LongTermMemory;
import com.davidparry.factory.domain.longterm.LongTermReference;
import com.davidparry.factory.domain.longterm.LongTermSettings;
import com.davidparry.factory.domain.longterm.Proposition;
import com.davidparry.factory.domain.longterm.PropositionQuery;
import com.davidparry.factory.domain.longterm.PropositionRepository;
import com.davidparry.factory.domain.longterm.PropositionStatus;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.SessionView;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.model.TokenEstimator;
import com.davidparry.factory.testsupport.JsonFixtures;
import com.davidparry.factory.testsupport.MutableClock;

import static org.assertj.core.api.Assertions.assertThat;

class FactCandidatesTest {

    private static final ContextId BILLING = new ContextId("product:billing");

    private static final LongTermReference ANSWERS = new LongTermReference("this product's conventions",
            EnumSet.of(KnowledgeType.PROCEDURAL), 0.5, PropositionQuery.Order.IMPORTANCE, 5, false);

    private static final TokenEstimator CHARS = String::length;

    private final MutableClock clock = new MutableClock(Instant.parse("2026-10-01T00:00:00Z"));

    private final InMemoryPropositionRepository propositions = new InMemoryPropositionRepository();

    private final LongTermMemory longTerm = new LongTermMemory(this.propositions, this.clock,
            LongTermSettings.defaults());

    @Test
    void anAgentWithoutALongTermReferenceIsOfferedNoFacts() {
        save("Q: currency? A: EUR");

        assertThat(new FactCandidates(this.longTerm).offer(query(null, List.of(BILLING))))
                .isEqualTo(CandidateOffer.none());
    }

    @Test
    void theEagerFactsOfTheWorksContextsAreOfferedAsCurrentContextForTheResponse() {
        Proposition answer = save("Q: currency? A: EUR");

        CandidateOffer offer = new FactCandidates(this.longTerm).offer(query(ANSWERS, List.of(BILLING)));

        assertThat(offer.candidates()).singleElement().satisfies(offered -> {
            assertThat(offered.candidate()).isEqualTo(LongTermCandidates.of(answer, CHARS));
            assertThat(offered.traits()).isEqualTo(CandidateTraits.fact(BILLING.value(), true));
        });
        assertThat(offer.generation()).isZero();
        assertThat(offer.staged()).isFalse();
        assertThat(new FactCandidates(this.longTerm).offer(query(ANSWERS, List.of())).candidates())
                .as("a work that runs in no context sees no facts").isEmpty();
    }

    /** A staged block's facts are offered as staged, for the composer to hold back. */
    @Test
    void aStagedBlocksFactsAreOfferedAsStaged() {
        Proposition answer = save("Q: currency? A: EUR");
        LongTermReference staged = new LongTermReference("settled choices", EnumSet.of(KnowledgeType.PROCEDURAL), 0.5,
                PropositionQuery.Order.IMPORTANCE, 5, false, true);

        CandidateOffer offer = new FactCandidates(this.longTerm).offer(query(staged, List.of(BILLING)));

        assertThat(offer.staged()).isTrue();
        assertThat(offer.candidates()).extracting(OfferedCandidate::candidate)
                .containsExactly(LongTermCandidates.of(answer, CHARS));
    }

    /** A store that hands back a fact after it stopped holding does not make it current. */
    @Test
    void aFactThatNoLongerHoldsIsOfferedAsRetired() {
        Proposition contested = Proposition.stated(BILLING, "qa:currency", "Q: currency? A: USD",
                KnowledgeType.PROCEDURAL, 1.0, 0.8, 0, false, null, "human:human", this.clock.instant())
                .withStatus(PropositionStatus.CONTESTED);
        LongTermMemory careless = new LongTermMemory(new Returning(contested), this.clock, LongTermSettings.defaults());

        assertThat(new FactCandidates(careless).offer(query(ANSWERS, List.of(BILLING))).candidates())
                .singleElement().extracting(OfferedCandidate::traits)
                .isEqualTo(CandidateTraits.fact(BILLING.value(), false));
    }

    @Test
    void theFactsAnAnsweredCallWasShownAreMarkedAccessed() {
        Proposition shown = save("Q: currency? A: EUR");
        Proposition other = save("Q: scope? A: billing only");
        this.clock.advance(Duration.ofMinutes(3));

        new FactCandidates(this.longTerm).shown(List.of("e3", "p" + shown.id()));

        assertThat(this.propositions.findById(shown.id()).orElseThrow().lastAccessed()).isEqualTo(this.clock.instant());
        assertThat(this.propositions.findById(other.id()).orElseThrow().lastAccessed())
                .isNotEqualTo(this.clock.instant());
    }

    private Proposition save(String text) {
        return this.propositions.save(Proposition.stated(BILLING, "s:" + text, text, KnowledgeType.PROCEDURAL, 1.0, 0.8,
                0, false, null, "human:human", this.clock.instant()));
    }

    private static MemoryQuery query(LongTermReference reference, List<ContextId> contexts) {
        AgentSpec<String, String> spec = AgentSpec.of(new AgentId("probe"), String.class, String.class)
                .modelRole(ModelRole.DECISION)
                .systemPrompt("You recall.")
                .longTerm(reference)
                .userMessage(input -> input)
                .build();
        return new MemoryQuery(spec, "task", new WorkId("w"), 0, contexts,
                new SessionView(new InMemoryMemoryStore(Clock.systemUTC()), JsonFixtures.codec()), CHARS);
    }

    /** Answers every query with one proposition, whatever the query asks for. */
    private record Returning(Proposition proposition) implements PropositionRepository {

        @Override
        public Proposition save(Proposition saved) {
            return saved;
        }

        @Override
        public Optional<Proposition> findById(UUID id) {
            return Optional.empty();
        }

        @Override
        public List<Proposition> query(PropositionQuery query, Instant now) {
            return List.of(this.proposition);
        }

        @Override
        public List<Proposition> findBySubject(ContextId context, String subject) {
            return List.of();
        }

        @Override
        public void touchAccessed(Collection<UUID> ids, Instant now) {
        }
    }
}
