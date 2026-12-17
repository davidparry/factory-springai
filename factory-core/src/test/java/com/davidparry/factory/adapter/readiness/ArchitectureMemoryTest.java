package com.davidparry.factory.adapter.readiness;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.memory.InMemoryContextLocks;
import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.adapter.memory.InMemoryPropositionRepository;
import com.davidparry.factory.domain.longterm.GateAdmissionPolicy;
import com.davidparry.factory.domain.longterm.MemoryAdmissionService;
import com.davidparry.factory.domain.longterm.LongTermSettings;
import com.davidparry.factory.domain.longterm.Proposition;
import com.davidparry.factory.domain.longterm.PropositionStatus;
import com.davidparry.factory.domain.memory.BoardView;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.readiness.ArchitectureArea;
import com.davidparry.factory.domain.readiness.ArchitectureLayout;
import com.davidparry.factory.domain.readiness.ArchitectureRecord;
import com.davidparry.factory.domain.readiness.AreaBrief;
import com.davidparry.factory.domain.readiness.RequirementsProposer;
import com.davidparry.factory.testsupport.JsonFixtures;

import static org.assertj.core.api.Assertions.assertThat;

class ArchitectureMemoryTest {

    private static final String URL = "https://github.com/acme/widget";

    private static final WorkId WORK = new WorkId("1de6bcdb-0467-41ae-83b3-8edde109bb7c");

    private final InMemoryMemoryStore memory = new InMemoryMemoryStore(Clock.systemUTC());

    private final InMemoryPropositionRepository propositions = new InMemoryPropositionRepository();

    private final ArchitectureMemory architectures = new ArchitectureMemory(this.propositions,
            new MemoryAdmissionService(this.propositions, new GateAdmissionPolicy(LongTermSettings.defaults()), new InMemoryContextLocks()),
            Clock.fixed(Instant.parse("2026-12-11T12:00:00Z"), ZoneOffset.UTC));

    @Test
    void theSameFingerprintIsReusedAndAChangedAreaIsTheOnlyBriefRewritten() {
        BoardView board = board();
        ArchitectureRecord first = record("abc", "a modular monolith", "billing-hash", "catalog-hash");
        this.architectures.pin(board, first);
        assertThat(this.architectures.active(URL).orElseThrow().fingerprint()).isEqualTo(first.fingerprint());
        assertThat(this.architectures.recall(board, URL, "billing", "billing-hash", "bills")).isEqualTo("bills");

        String again = this.architectures.recall(board, URL, "billing", "billing-hash", "rewritten");
        assertThat(again).as("an unchanged source hash keeps the stored brief").isEqualTo("bills");

        assertThat(this.architectures.recall(board, URL, "billing", "billing-next", "bills again")).isEqualTo("bills again");
        AreaBrief billing = this.architectures.activeArea(URL, "billing").orElseThrow();
        assertThat(billing.sourceHash()).isEqualTo("billing-next");
        assertThat(billing.text()).isEqualTo("bills again");
        assertThat(this.architectures.active(URL).orElseThrow().understandingHash())
                .isEqualTo(ArchitectureLayout.understanding(first.narrative(), List.of(billing)))
                .isNotEqualTo(first.understandingHash());

        List<Proposition> stored = this.propositions.findBySubject(RequirementsProposer.APPLICATION,
                ArchitectureRecord.subject(URL, "billing"));
        assertThat(stored).hasSize(2);
        assertThat(stored.getFirst().status()).isEqualTo(PropositionStatus.SUPERSEDED);
        assertThat(stored.get(1).status()).isEqualTo(PropositionStatus.ACTIVE);
    }

    @Test
    void aPassWithoutMemoryReturnsTheExcerptAndStoresNothing() {
        assertThat(ArchitectureMemory.none().recall(board(), URL, "billing", "hash", "bills")).isEqualTo("bills");
        assertThat(ArchitectureMemory.none().recall(board(), URL, "billing", "hash", null)).isEmpty();
        assertThat(ArchitectureMemory.none().active(URL)).isEmpty();
        assertThat(ArchitectureMemory.none().activeArea(URL, "billing")).isEmpty();
        ArchitectureMemory.none().pin(board(), record("abc", "narrative", "one", "two"));
        assertThat(this.propositions.findBySubject(RequirementsProposer.APPLICATION, ArchitectureRecord.subject(URL)))
                .isEmpty();
    }

    @Test
    void aChangedAreaRewritesTheUnderstandingFromTheBriefsThatStillMatch() {
        BoardView board = board();
        assertThat(this.architectures.active(URL)).isEmpty();
        assertThat(this.architectures.activeArea(URL, "billing")).isEmpty();
        assertThat(this.architectures.recall(board, URL, "billing", "billing-hash", null)).isEmpty();
        assertThat(this.architectures.active(URL)).isEmpty();
        assertThat(this.architectures.activeArea(URL, "billing").orElseThrow().text()).isEmpty();

        ArchitectureRecord first = record("abc", "a modular monolith", "billing-hash", "catalog-hash");
        this.architectures.pin(board, first);
        this.architectures.recall(board, URL, "catalog", "not-the-rollup", words("item"));
        String skipped = this.architectures.recall(board, URL, "billing", "billing-next", words("bill"));
        assertThat(skipped).isEqualTo(words("bill"));
        assertThat(this.architectures.active(URL).orElseThrow().understandingHash())
                .isEqualTo(ArchitectureLayout.understanding(first.narrative(),
                        List.of(this.architectures.activeArea(URL, "billing").orElseThrow())));

        this.architectures.recall(board, URL, "catalog", "catalog-hash", words("shelf"));
        String rewritten = this.architectures.recall(board, URL, "billing", "billing-final", words("ledger"));
        AreaBrief billing = this.architectures.activeArea(URL, "billing").orElseThrow();
        AreaBrief catalog = this.architectures.activeArea(URL, "catalog").orElseThrow();
        assertThat(rewritten).isEqualTo(words("ledger"));
        assertThat(catalog.sourceHash()).isEqualTo("catalog-hash");
        assertThat(this.architectures.active(URL).orElseThrow().understandingHash())
                .isEqualTo(ArchitectureLayout.understanding(first.narrative(), List.of(billing, catalog)));
    }

    /** Long enough, and different enough, that two area briefs are not the same question. */
    private static String words(String prefix) {
        StringBuilder body = new StringBuilder();
        for (int index = 0; index < 40; index++) {
            body.append(prefix).append(index).append(' ');
        }
        return body.toString().strip();
    }

    @Test
    void aBoardWithNoRequirementsPinsAtTheFirstSequence() {
        WorkId bare = new WorkId("bare-work");
        BoardView board = new BoardView(this.memory, JsonFixtures.codec(), bare);
        this.architectures.pin(board, record("abc", "narrative", "one", "two"));

        assertThat(this.propositions.findBySubject(RequirementsProposer.APPLICATION, ArchitectureRecord.subject(URL))
                .getFirst().sources().getFirst().sequence()).isEqualTo(1);
    }

    private ArchitectureRecord record(String commit, String narrative, String billing, String catalog) {
        List<ArchitectureArea> areas = List.of(new ArchitectureArea("billing", "billing (1 files)", billing),
                new ArchitectureArea("catalog", "catalog (1 files)", catalog));
        return new ArchitectureRecord(URL, "CL:01", commit, ArchitectureLayout.fingerprint(commit, areas),
                ArchitectureLayout.understanding(narrative, List.of()), narrative, areas);
    }

    private BoardView board() {
        BoardView board = new BoardView(this.memory, JsonFixtures.codec(), WORK);
        this.memory.append(WORK, this.memory.head(WORK), Producer.source("requirements-fetcher"),
                List.of(new NewEntry(MemoryId.REQUIREMENTS, "String", "Must do X.")));
        return board;
    }
}
