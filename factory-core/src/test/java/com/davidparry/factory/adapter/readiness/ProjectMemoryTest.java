package com.davidparry.factory.adapter.readiness;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.memory.InMemoryContextLocks;
import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.adapter.memory.InMemoryPropositionRepository;
import com.davidparry.factory.domain.longterm.Authority;
import com.davidparry.factory.domain.longterm.GateAdmissionPolicy;
import com.davidparry.factory.domain.longterm.KnowledgeType;
import com.davidparry.factory.domain.longterm.LongTermSettings;
import com.davidparry.factory.domain.longterm.MemoryAdmissionService;
import com.davidparry.factory.domain.longterm.Proposition;
import com.davidparry.factory.domain.longterm.PropositionStatus;
import com.davidparry.factory.domain.memory.BoardView;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.readiness.RequirementsProposer;
import com.davidparry.factory.domain.testing.ProjectFacts;
import com.davidparry.factory.testsupport.JsonFixtures;

import static org.assertj.core.api.Assertions.assertThat;

class ProjectMemoryTest {

    private static final String URL = "https://github.com/acme/shop.git";

    private static final WorkId WORK = new WorkId("1de6bcdb-0467-41ae-83b3-8edde109bb7c");

    private final InMemoryMemoryStore memory = new InMemoryMemoryStore(Clock.systemUTC());

    private final InMemoryPropositionRepository propositions = new InMemoryPropositionRepository();

    private final ProjectMemory projects = new ProjectMemory(this.propositions,
            new MemoryAdmissionService(this.propositions, new GateAdmissionPolicy(LongTermSettings.defaults()),
                    new InMemoryContextLocks()),
            Clock.fixed(Instant.parse("2026-12-17T12:00:00Z"), ZoneOffset.UTC));

    @Test
    void theFactsArePinnedOnceAndAChangedBuildSupersedesThem() {
        BoardView board = board();
        ProjectFacts.Checkout first = checkout("f1", "bdd-missing");

        assertThat(this.projects.active(URL)).isEmpty();
        assertThat(this.projects.remember(board, URL, first)).isTrue();
        assertThat(this.projects.remember(board, URL, first)).as("the same facts are not stored twice").isFalse();
        assertThat(this.projects.active(URL)).contains(ProjectMemory.text(first));

        ProjectFacts.Checkout setUp = checkout("f2");
        record(new ProjectFacts(List.of(setUp)));
        assertThat(this.projects.remember(board, URL, setUp)).isTrue();

        List<Proposition> stored = this.propositions.findBySubject(RequirementsProposer.APPLICATION,
                ProjectMemory.subject(URL));
        assertThat(stored).extracting(Proposition::status)
            .containsExactly(PropositionStatus.SUPERSEDED, PropositionStatus.ACTIVE);
        Proposition active = stored.get(1);
        assertThat(active.text()).isEqualTo(ProjectMemory.text(setUp))
            .startsWith("How this product builds and tests, read at build fingerprint f2:\nCheckout shop (" + URL + ")")
            .contains("Gaps: none");
        assertThat(active.type()).isEqualTo(KnowledgeType.SEMANTIC);
        assertThat(active.pinned()).isTrue();
        assertThat(active.authority()).isEqualTo(Authority.AGENT_OBSERVATION);
        assertThat(active.producer()).isEqualTo("source:project-inspect");
        assertThat(active.sources().getFirst().sequence()).isEqualTo(2);
        assertThat(this.projects.active(URL)).as("the superseded record is passed over").contains(active.text());
        assertThat(this.projects.remember(board, URL, setUp)).isFalse();
    }

    @Test
    void noMemoryOrNoUrlStoresNothing() {
        assertThat(ProjectMemory.none().remember(board(), URL, checkout("f1"))).isFalse();
        assertThat(ProjectMemory.none().active(URL)).isEmpty();
        assertThat(this.projects.remember(board(), null, checkout("f1"))).isFalse();
        assertThat(this.projects.remember(board(), " ", checkout("f1"))).isFalse();
        assertThat(this.propositions.findBySubject(RequirementsProposer.APPLICATION, ProjectMemory.subject(URL)))
            .isEmpty();
    }

    @Test
    void aBoardWithNoFactsYetPinsAtTheFirstSequence() {
        BoardView bare = new BoardView(this.memory, JsonFixtures.codec(), new WorkId("bare-work"));

        assertThat(this.projects.remember(bare, URL, checkout("f1"))).isTrue();
        assertThat(this.propositions.findBySubject(RequirementsProposer.APPLICATION, ProjectMemory.subject(URL))
            .getFirst().sources().getFirst().sequence()).isEqualTo(1);
    }

    private static ProjectFacts.Checkout checkout(String fingerprint, String... gaps) {
        ProjectFacts.Unit unit = new ProjectFacts.Unit(".", "maven", List.of("java"),
                new ProjectFacts.Build("pom.xml", "mvnw", true, List.of()), "com.shop", List.of("com.shop.Cart"),
                List.of(), List.of(), null, List.of(gaps), List.of(), true);
        return new ProjectFacts.Checkout("shop", URL, fingerprint, List.of(unit), "");
    }

    private BoardView board() {
        record(new ProjectFacts(List.of(checkout("f1", "bdd-missing"))));
        return new BoardView(this.memory, JsonFixtures.codec(), WORK);
    }

    private void record(ProjectFacts facts) {
        this.memory.append(WORK, this.memory.head(WORK), Producer.source("run-coordinator"),
                List.of(JsonFixtures.codec().entry(MemoryId.PROJECT, facts)));
    }
}
