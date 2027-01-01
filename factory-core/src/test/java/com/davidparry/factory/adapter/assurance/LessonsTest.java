package com.davidparry.factory.adapter.assurance;

import java.time.Clock;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.domain.assurance.Judged;
import com.davidparry.factory.domain.assurance.SecurityFinding;
import com.davidparry.factory.domain.assurance.SecurityReport;
import com.davidparry.factory.domain.assurance.SecurityReview;
import com.davidparry.factory.domain.assurance.Severity;
import com.davidparry.factory.domain.assurance.Violation;
import com.davidparry.factory.domain.improvement.ChangeKind;
import com.davidparry.factory.domain.improvement.Finding;
import com.davidparry.factory.domain.improvement.FindingStore;
import com.davidparry.factory.domain.improvement.Judgment;
import com.davidparry.factory.domain.improvement.Verdict;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.ApplicationLocator;
import com.davidparry.factory.domain.run.RunBoard;
import com.davidparry.factory.domain.run.SessionIndex;
import com.davidparry.factory.testsupport.JsonFixtures;

import static org.assertj.core.api.Assertions.assertThat;

class LessonsTest {

    private final MemoryStore memory = new InMemoryMemoryStore(Clock.systemUTC());

    private final FindingStore store = new FindingStore(this.memory, JsonFixtures.codec());

    private final Lessons lessons = new Lessons(this.store);

    @Test
    void aRejectedJudgmentIsKeptAndAFirstAcceptanceVerifiesIt() {
        WorkId work = new WorkId("REQ-7");
        this.lessons.judged(work, Judged.of("architecture.survey#1", "architecture.survey", "quality.judge", 12,
                score(40)), false);
        assertThat(this.store.all()).singleElement().extracting(Finding::status).isEqualTo(Finding.Status.OPEN);

        this.lessons.judged(work, Judged.of("architecture.survey#1", "architecture.survey", "quality.judge", 12,
                score(90)), true);
        assertThat(this.store.all()).singleElement().extracting(Finding::status).isEqualTo(Finding.Status.OPEN);

        this.lessons.judged(work, Judged.of("architecture.survey#1", "architecture.survey", "quality.judge", 12,
                score(90)), false);
        assertThat(this.store.all()).singleElement().extracting(Finding::status).isEqualTo(Finding.Status.VERIFIED);
    }

    @Test
    void aBaselineReassessesEarlierSecurityFindingsAndLaterCheckpointsReportThem() {
        SecurityFinding medium = new SecurityFinding("auth", "medium", "Open port", "file", "close it", "");
        SecurityFinding low = new SecurityFinding("logs", "low", "verbose", "file", "quiet it", "");
        this.lessons.reviewed("shop", "w1", SecurityReport.of(SecurityReport.BASELINE,
                new SecurityReview("seen", 0.8, List.of(medium, low), List.of(), List.of())));
        assertThat(this.store.all()).singleElement().extracting(Finding::title).isEqualTo("Open port");

        this.lessons.reviewed("shop", "w2", SecurityReport.of(SecurityReport.BASELINE,
                new SecurityReview("clear", 0.9, List.of(), List.of(), List.of())));
        assertThat(this.store.all()).singleElement().extracting(Finding::status).isEqualTo(Finding.Status.VERIFIED);

        this.lessons.reviewed("shop", "w3", SecurityReport.of(SecurityReport.DESIGN,
                new SecurityReview("seen", 0.8, List.of(medium), List.of(), List.of())));
        assertThat(this.store.all()).extracting(Finding::status).contains(Finding.Status.REOPENED);
    }

    @Test
    void violationsFailuresAndTriageAreKeptAndAStoreFailureDoesNotEscape() {
        WorkId work = new WorkId("REQ-7");
        this.lessons.violated(work, "readiness", new Violation(Violation.PRECONDITION, "high", "readiness",
                "architecture.survey has not succeeded"));
        this.lessons.failed(work, "readiness", "schema-invalid");
        this.lessons.triaged(work, new Judgment("readiness", Verdict.MISSED, ChangeKind.PACK, "ask one question",
                List.of(), null));
        this.lessons.triaged(work, new Judgment("readiness", Verdict.PARTIAL, ChangeKind.INSTRUCTION, "ask again",
                List.of(), null));
        this.lessons.triaged(work, new Judgment("readiness", Verdict.MET, ChangeKind.NONE, "met", List.of(), null));
        assertThat(this.store.all()).isNotEmpty();

        FindingStore broken = new FindingStore(new InMemoryMemoryStore(Clock.systemUTC()) {
            @Override
            public java.util.List<com.davidparry.factory.domain.memory.MemoryEntry> append(WorkId work, long expectedHead,
                    Producer producer, List<NewEntry> entries) {
                throw new IllegalStateException("store down");
            }
        }, JsonFixtures.codec());
        new Lessons(broken).failed(work, "readiness", "schema-invalid");
    }

    @Test
    void theScopeIsTheRepositoryThenTheLocatorThenTheClientThenTheWork() {
        RunBoard board = new RunBoard(this.memory, JsonFixtures.codec(), new WorkId("REQ-7"));
        assertThat(Lessons.scope(board)).isEqualTo("REQ-7");

        new SessionIndex(this.memory).bind("CL:01", board.work());
        assertThat(Lessons.scope(board)).isEqualTo("CL:01");

        board.record(ApplicationLocator.parse("/tmp/shop"));
        assertThat(Lessons.scope(board)).isEqualTo("/tmp/shop");

        board.appendAtHead(Producer.human(), List.of(JsonFixtures.codec().entry(
                com.davidparry.factory.domain.memory.MemoryId.PRIOR_QA,
                "Use https://github.com/acme/shop")));
        assertThat(Lessons.scope(board)).isEqualTo("https://github.com/acme/shop");
    }

    private static com.davidparry.factory.domain.assurance.Assessment score(int value) {
        return new com.davidparry.factory.domain.assurance.Assessment(
                List.of(new com.davidparry.factory.domain.assurance.Assessment.Score("fits", value, "seen")), 70, 0.9,
                List.of("thin"), List.of("add tests"));
    }
}
