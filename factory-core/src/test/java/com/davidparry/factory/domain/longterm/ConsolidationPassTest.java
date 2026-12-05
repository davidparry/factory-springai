package com.davidparry.factory.domain.longterm;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.memory.InMemoryPropositionRepository;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.WorkId;

import static org.assertj.core.api.Assertions.assertThat;

class ConsolidationPassTest {

    private static final ContextId BILLING = new ContextId("product:billing");

    private static final Instant NOW = Instant.parse("2026-10-01T00:00:00Z");

    private final InMemoryPropositionRepository repository = new InMemoryPropositionRepository();

    private final ConsolidationPass pass = new ConsolidationPass(this.repository, LongTermSettings.defaults());

    @Test
    void fewerThanTheThresholdAreLeftAlone() {
        this.repository.save(answer("qa:a", "Q: a? A: 1"));
        this.repository.save(answer("qa:b", "Q: b? A: 2"));

        this.pass.consolidate(BILLING, NOW);

        assertThat(this.repository.query(PropositionQuery.forContext(BILLING), NOW))
                .extracting(Proposition::level)
                .containsExactly(0, 0);
    }

    @Test
    void threeStatementsOfOneTypeBecomeALevelOneSummaryAndALaterPassSupersedesIt() {
        this.repository.save(answer("qa:a", "Q: a? A: 1"));
        this.repository.save(answer("qa:b", "Q: b? A: 2"));
        this.repository.save(answer("qa:c", "Q: c? A: 3"));

        this.pass.consolidate(BILLING, NOW);

        List<Proposition> active = this.repository.query(PropositionQuery.forContext(BILLING), NOW);
        assertThat(active).filteredOn(proposition -> proposition.level() == 1).singleElement().satisfies(summary -> {
            assertThat(summary.subject()).isEqualTo("summary:procedural");
            assertThat(summary.text()).contains("Q: a? A: 1", "Q: c? A: 3");
            assertThat(summary.confidence()).isEqualTo(1.0);
        });

        this.repository.save(answer("qa:d", "Q: d? A: 4"));
        this.pass.consolidate(BILLING, NOW);

        assertThat(this.repository.findBySubject(BILLING, "summary:procedural"))
                .extracting(Proposition::status)
                .containsExactlyInAnyOrder(PropositionStatus.SUPERSEDED, PropositionStatus.ACTIVE);
        assertThat(this.repository.query(PropositionQuery.forContext(BILLING), NOW)
                .stream()
                .filter(proposition -> proposition.level() == 1)
                .toList()).singleElement()
                .extracting(Proposition::text)
                .asString()
                .contains("Q: d? A: 4");

        this.repository.save(answer("qa:e", "Q: e? A: 5"));
        this.pass.consolidate(BILLING, NOW);

        assertThat(this.repository.findBySubject(BILLING, "summary:procedural"))
                .as("a summary already superseded stays as it was")
                .extracting(Proposition::status)
                .containsExactlyInAnyOrder(PropositionStatus.SUPERSEDED, PropositionStatus.SUPERSEDED,
                        PropositionStatus.ACTIVE);
    }

    private Proposition answer(String subject, String text) {
        return Proposition.stated(BILLING, subject, text, KnowledgeType.PROCEDURAL, 1.0, 0.8, 0, true,
                new SourceRef(new WorkId("w1"), 1), "human:human", NOW);
    }
}
