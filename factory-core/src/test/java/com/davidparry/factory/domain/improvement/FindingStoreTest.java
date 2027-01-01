package com.davidparry.factory.domain.improvement;

import java.time.Clock;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentSpec;
import com.davidparry.factory.domain.agent.MemoryQuery;
import com.davidparry.factory.domain.agent.ModelRole;
import com.davidparry.factory.domain.assurance.Severity;
import com.davidparry.factory.domain.memory.MemoryConflictException;
import com.davidparry.factory.domain.memory.MemoryEntry;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.SessionView;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.testsupport.JsonFixtures;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FindingStoreTest {

    private final AtomicInteger conflicts = new AtomicInteger();

    private final InMemoryMemoryStore memory = new InMemoryMemoryStore(Clock.systemUTC()) {
        @Override
        public List<MemoryEntry> append(WorkId work, long expectedHead, Producer producer, List<NewEntry> entries) {
            if (this.conflictsLeft()) {
                throw new MemoryConflictException(work, expectedHead, expectedHead + 1);
            }
            return super.append(work, expectedHead, producer, entries);
        }

        private boolean conflictsLeft() {
            return FindingStoreTest.this.conflicts.getAndDecrement() > 0;
        }
    };

    private final FindingStore store = new FindingStore(this.memory, JsonFixtures.codec());

    private static Finding finding(Finding.Category category, String scope, String area, String title, String source) {
        return Finding.open(category, scope, area, title, source, "w1", "seen", Severity.HIGH, "impact", "fix it",
                "gone");
    }

    private static Finding app(String title) {
        return finding(Finding.Category.APPLICATION, "shop", "auth", title, "security.review");
    }

    @Test
    void theSameFindingIsKeptOnceAndReopensAfterAFix() {
        Finding first = this.store.report(app("Open port"));
        assertThat(first.priority()).isEqualTo(2);
        assertThat(this.store.report(app("open  port")).seen()).isEqualTo(2);
        assertThat(this.store.move(first.id(), Finding.Status.FIXED)).get().extracting(Finding::status)
                .isEqualTo(Finding.Status.FIXED);
        assertThat(this.store.report(app("Open port")).status()).isEqualTo(Finding.Status.REOPENED);
        assertThat(this.store.all()).hasSize(1);
        assertThat(this.store.move("none", Finding.Status.FIXED)).isEmpty();
        assertThat(this.store.codec()).isNotNull();
        assertThat(Finding.Status.OPEN.active()).isTrue();
        assertThat(Finding.Status.FIXED.active()).isFalse();
        assertThat(Finding.Status.VERIFIED.active()).isFalse();
        this.store.move(first.id(), Finding.Status.VERIFIED);
        assertThat(this.store.report(app("Open port")).status()).isEqualTo(Finding.Status.REOPENED);
    }

    @Test
    void aFindingNoLongerMadeInTheSameScopeIsVerified() {
        Finding kept = this.store.report(app("kept"));
        Finding gone = this.store.report(app("gone"));
        this.store.reassessAll("shop", "security.review", List.of(app("kept")));
        assertThat(status(kept)).isEqualTo(Finding.Status.OPEN);
        assertThat(status(gone)).isEqualTo(Finding.Status.VERIFIED);
        this.store.reassessAll("shop", "security.review", List.of(app("kept")));
        assertThat(status(kept)).isEqualTo(Finding.Status.OPEN);
        this.store.report(finding(Finding.Category.APPLICATION, "bank", "auth", "theirs", "security.review"));
        this.store.report(finding(Finding.Category.APPLICATION, "shop", "auth", "other-source", "judge"));
        this.store.reassessAll("shop", "security.review", List.of(app("kept")));
        assertThat(status(kept)).isEqualTo(Finding.Status.OPEN);
    }

    @Test
    void aFindingNoLongerMadeInTheSameAreaIsVerified() {
        Finding kept = this.store.report(app("kept"));
        Finding gone = this.store.report(app("gone"));
        Finding other = this.store.report(finding(Finding.Category.APPLICATION, "shop", "auth", "x", "judge"));
        this.store.report(finding(Finding.Category.APPLICATION, "bank", "auth", "x", "security.review"));
        this.store.report(finding(Finding.Category.APPLICATION, "shop", "logs", "x", "security.review"));
        this.store.reassess("shop", "auth", "security.review", List.of(app("kept")));
        this.store.reassess("shop", "auth", "security.review", List.of(app("kept")));
        assertThat(status(kept)).isEqualTo(Finding.Status.OPEN);
        assertThat(status(gone)).isEqualTo(Finding.Status.VERIFIED);
        assertThat(status(other)).isEqualTo(Finding.Status.OPEN);
    }

    private Finding.Status status(Finding finding) {
        return this.store.all().stream().filter(held -> held.id().equals(finding.id())).findFirst().orElseThrow()
                .status();
    }

    @Test
    void aConflictingWriteIsTriedAgain() {
        this.conflicts.set(1);
        this.store.report(app("a"));
        this.conflicts.set(FindingStore.TRIES);
        assertThatThrownBy(() -> this.store.report(app("b"))).isInstanceOf(MemoryConflictException.class);
    }

    private MemoryQuery query(String agent) {
        AgentSpec<String, String> spec = AgentSpec.of(new AgentId(agent), String.class, String.class)
                .modelRole(ModelRole.DESIGN).systemPrompt("You design.").userMessage(input -> input).build();
        return new MemoryQuery(spec, "task", new WorkId("w2"), 0, List.of(),
                new SessionView(this.memory, JsonFixtures.codec()), String::length);
    }

    @Test
    void laterPromptsSeeOpenFindingsOfTheirApplicationAndAgent() {
        FindingCandidates candidates = new FindingCandidates(this.store, Set.of("design.risks"), work -> "shop",
                text -> !text.contains("unsafe"));
        this.store.report(app("mine"));
        this.store.report(app("unsafe"));
        this.store.move(this.store.report(app("done")).id(), Finding.Status.FIXED);
        this.store.report(finding(Finding.Category.APPLICATION, "bank", "auth", "theirs", "s"));
        this.store.report(finding(Finding.Category.FRAMEWORK, Finding.FACTORY, "design.risks", "agent", "s"));
        this.store.report(finding(Finding.Category.FRAMEWORK, Finding.FACTORY, "readiness", "elsewhere", "s"));
        assertThat(candidates.offer(query("readiness")).candidates()).isEmpty();
        assertThat(candidates.offer(query("design.risks")).candidates())
                .extracting(offered -> offered.candidate().text())
                .containsExactly("[high] auth: mine. fix it", "[high] design.risks: agent. fix it");
    }
}
