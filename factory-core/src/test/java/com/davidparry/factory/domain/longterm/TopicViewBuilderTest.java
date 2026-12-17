package com.davidparry.factory.domain.longterm;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.memory.InMemoryPropositionRepository;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.WorkId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.tuple;

class TopicViewBuilderTest {

    private static final ContextId BILLING = new ContextId("product:billing");

    private static final Instant NOW = Instant.parse("2026-10-01T00:00:00Z");

    private static final Instant LATER = NOW.plus(Duration.ofDays(1));

    private final InMemoryPropositionRepository repository = new InMemoryPropositionRepository();

    private final TopicViewBuilder views = new TopicViewBuilder(this.repository, LongTermSettings.defaults(),
            String::length, 400);

    @Test
    void fewerThanTheThresholdAreLeftAlone() {
        this.repository.save(answer("qa:a", "Q: a? A: 1"));
        this.repository.save(answer("qa:b", "Q: b? A: 2"));

        this.views.consolidate(BILLING, NOW);

        assertThat(this.repository.query(PropositionQuery.forContext(BILLING), NOW))
                .extracting(Proposition::level)
                .containsExactly(0, 0);
    }

    /** The summary used to repeat every fact and to be written again on each pass, changed or not. */
    @Test
    void theViewNamesItsFactsWithoutRepeatingThemAndAnUnchangedContextKeepsIt() {
        this.repository.save(answer("qa:a", "Q: a? A: 1"));
        this.repository.save(answer("qa:b", "Q: b? A: 2"));
        this.repository.save(answer("qa:c", "Q: c? A: 3"));

        this.views.consolidate(BILLING, NOW);
        this.views.consolidate(BILLING, LATER);

        assertThat(this.repository.findBySubject(BILLING, "summary:procedural")).singleElement().satisfies(view -> {
            assertThat(view.level()).isEqualTo(1);
            assertThat(view.status()).isEqualTo(PropositionStatus.ACTIVE);
            assertThat(view.authority()).isEqualTo(Authority.INFERENCE);
            assertThat(view.revised()).isEqualTo(NOW);
            assertThat(view.text()).startsWith("Procedural knowledge, 3 facts (view ")
                    .endsWith("):\n- qa:a\n- qa:b\n- qa:c")
                    .doesNotContain("A: 1");
            assertThat(view.sources()).containsExactly(new SourceRef(new WorkId("w1"), 1));
        });
        assertThat(this.repository.query(PropositionQuery.forContext(BILLING).withLevels(0, 0), LATER)).hasSize(3);
    }

    @Test
    void aChangedFactRewritesTheViewAndTheOldViewStopsHolding() {
        this.repository.save(answer("qa:a", "Q: a? A: 1"));
        this.repository.save(answer("qa:b", "Q: b? A: 2"));
        Proposition c = this.repository.save(answer("qa:c", "Q: c? A: 3"));
        this.views.consolidate(BILLING, NOW);

        this.repository.save(c.corroborate(answer("qa:c", "Q: c? A: 3").withSources(
                List.of(new SourceRef(new WorkId("w2"), 4))), LATER));
        this.views.consolidate(BILLING, LATER);

        assertThat(this.repository.findBySubject(BILLING, "summary:procedural")).satisfiesExactly(
                old -> {
                    assertThat(old.status()).isEqualTo(PropositionStatus.SUPERSEDED);
                    assertThat(old.validity().to()).isEqualTo(LATER);
                },
                current -> {
                    assertThat(current.status()).isEqualTo(PropositionStatus.ACTIVE);
                    assertThat(current.sources()).contains(new SourceRef(new WorkId("w2"), 4));
                });

        this.views.consolidate(BILLING, LATER.plus(Duration.ofDays(1)));

        assertThat(this.repository.findBySubject(BILLING, "summary:procedural")).as("the rewritten view is kept")
                .extracting(Proposition::status, Proposition::revised)
                .containsExactly(tuple(PropositionStatus.SUPERSEDED, NOW), tuple(PropositionStatus.ACTIVE, LATER));
    }

    @Test
    void contestedSubjectsAreNamedFirstAndALegacySummaryGivesWayToTheView() {
        this.repository.save(answer("qa:a", "Q: a? A: 1"));
        this.repository.save(answer("qa:b", "Q: b? A: 2"));
        this.repository.save(answer("qa:c", "Q: c? A: 3"));
        this.repository.save(answer("qa:a", "Q: a? A: 9").withStatus(PropositionStatus.CONTESTED));
        this.repository.save(answer("summary:procedural", "Q: a? A: 1\nQ: b? A: 2\nQ: c? A: 3").withLevel(1));

        this.views.consolidate(BILLING, NOW);

        assertThat(this.repository.query(PropositionQuery.forContext(BILLING).withLevels(1, 1), NOW)).singleElement()
                .extracting(Proposition::text).asString()
                .startsWith("Procedural knowledge, 3 facts, 1 contested (view ")
                .endsWith("):\n- qa:a (contested)\n- qa:a\n- qa:b\n- qa:c");
        assertThat(this.repository.findBySubject(BILLING, "summary:procedural")).extracting(Proposition::status)
                .containsExactlyInAnyOrder(PropositionStatus.SUPERSEDED, PropositionStatus.ACTIVE);
    }

    @Test
    void aViewKeepsWithinItsBudgetAndSaysHowManyFactsItLeavesOut() {
        for (int i = 10; i < 40; i++) {
            this.repository.save(answer("qa:question " + i, "Q: question " + i + "? A: an answer"));
        }
        TopicViewBuilder small = new TopicViewBuilder(this.repository, LongTermSettings.defaults(), String::length, 120);

        small.consolidate(BILLING, NOW);

        assertThat(this.repository.findBySubject(BILLING, "summary:procedural")).singleElement()
                .extracting(Proposition::text).asString()
                .hasSizeLessThanOrEqualTo(120)
                .contains("- qa:question 10\n")
                .endsWith(" more not listed)");
    }

    @Test
    void aHeaderOverTheBudgetIsStillWrittenWithTheCountOfWhatItLeavesOut() {
        this.repository.save(answer("qa:a", "Q: a? A: 1"));
        this.repository.save(answer("qa:b", "Q: b? A: 2"));
        this.repository.save(answer("qa:c", "Q: c? A: 3"));

        new TopicViewBuilder(this.repository, LongTermSettings.defaults(), String::length, 1).consolidate(BILLING, NOW);

        assertThat(this.repository.findBySubject(BILLING, "summary:procedural")).singleElement()
                .extracting(Proposition::text).asString()
                .endsWith("):\n(3 more not listed)");
    }

    @Test
    void aBudgetOfNoTokensIsRefused() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new TopicViewBuilder(this.repository, LongTermSettings.defaults(), String::length, 0))
                .withMessage("A topic view needs a token budget of at least 1, not 0");
    }

    private static Proposition answer(String subject, String text) {
        return Proposition.stated(BILLING, subject, text, KnowledgeType.PROCEDURAL, 1.0, 0.8, 0, true,
                new SourceRef(new WorkId("w1"), 1), "human:human", NOW);
    }
}
