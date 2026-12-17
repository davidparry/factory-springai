package com.davidparry.factory.domain.agent;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.domain.memory.CompactSettings;
import com.davidparry.factory.domain.memory.MemoryEntry;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryRead;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.ReadOrder;
import com.davidparry.factory.domain.memory.ReadPriority;
import com.davidparry.factory.domain.memory.SessionProjector;
import com.davidparry.factory.domain.memory.SessionReducer;
import com.davidparry.factory.domain.memory.SessionView;
import com.davidparry.factory.domain.memory.TextDigest;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.model.ContextBudget;
import com.davidparry.factory.domain.model.TokenEstimator;
import com.davidparry.factory.testsupport.JsonFixtures;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ContextPlannerTest {

    private static final WorkId WORK = new WorkId("w");

    private static final AgentId AGENT = new AgentId("probe");

    /** One token per character keeps the arithmetic in these tests readable. */
    private static final TokenEstimator CHARS = text -> text == null ? 0 : text.length();

    private final InMemoryMemoryStore memory = new InMemoryMemoryStore(Clock.systemUTC());

    private final SessionView board = new SessionView(this.memory, JsonFixtures.codec());

    private final ContextPlanner planner = new ContextPlanner(CHARS, MemorySelector.none());

    @Test
    void aPlannerWithoutASelectorPlansAsOneThatNeverChooses() {
        post(MemoryId.REQUIREMENTS, "Must do X.");
        ContextRequest request = request("task", List.of(MemoryRead.latest(MemoryId.REQUIREMENTS)),
                ContextBudget.unbounded());

        assertThat(new ContextPlanner(CHARS, null).plan(request)).isEqualTo(this.planner.plan(request));
    }

    /**
     * Without a profile or a projection the fingerprint is what it always was, so a retry recorded
     * before either existed still reuses its selection; with either, it names a new competition.
     */
    @Test
    void theProfileAndTheSessionGenerationJoinTheFingerprintOnlyWhenThereIsOne() {
        ContextCandidate answer = new ContextCandidate("e1", "prior-qa", "Q: currency? A: EUR", ReadPriority.PREFERRED,
                1, 10);
        ContextRequest plain = ContextRequest.of(AGENT, "task", List.of(answer), ContextBudget.unbounded());

        String fingerprint = this.planner.plan(plain).fingerprint();

        assertThat(fingerprint).isEqualTo(TextDigest.sha256("|e1:PREFERRED:10").substring(0, 16));
        assertThat(this.planner.plan(plain.withMemory(List.of(answer), "revision", 0)).fingerprint())
                .isNotEqualTo(fingerprint);
        assertThat(this.planner.plan(plain.withMemory(List.of(answer), null, 4)).fingerprint())
                .isNotEqualTo(fingerprint);
    }

    @Test
    void aPlanNamesTheRoomMemoryHadAfterTheTask() {
        ContextBudget budget = new ContextBudget(490, 40, 50);

        ContextPlan plan = plan("task", List.of(), budget);

        assertThat(plan.memoryBudget()).isEqualTo(budget.availableForMemory(plan.taskTokens()));
    }

    @Test
    void emptyMemoriesLeaveTheTaskInputAlone() {
        ContextPlan plan = plan("task", List.of(), ContextBudget.unbounded());

        assertThat(plan.userMessage()).isEqualTo("task");
        assertThat(plan.outcome()).isEqualTo(ContextPlan.Outcome.FIT);
        assertThat(plan.taskTokens()).isEqualTo(4);
    }

    @Test
    void namedSlicesArePrefixedThenTheTaskInputFollows() {
        post(MemoryId.REQUIREMENTS, "Must do X.");
        post(MemoryId.DECISIONS, "previous READY");

        String assembled = plan("now decide", List.of(MemoryRead.latest(MemoryId.REQUIREMENTS),
                MemoryRead.all(MemoryId.PRIOR_QA), MemoryRead.latest(MemoryId.DECISIONS)), ContextBudget.unbounded())
                .userMessage();

        assertThat(assembled).startsWith("## Memory: requirements\nMust do X.\n\n")
                .contains("## Memory: decisions\nprevious READY")
                .doesNotContain("prior-qa")
                .endsWith("now decide");
    }

    @Test
    void aLatestReadShowsTheNewestEntryAndAnAllReadShowsEveryEntryOldestFirst() {
        post(MemoryId.DECISIONS, "first verdict");
        post(MemoryId.DECISIONS, "second verdict");
        post(MemoryId.PRIOR_QA, "Q: scope? A: billing only");
        post(MemoryId.PRIOR_QA, "Q: currency? A: EUR");

        String assembled = plan("now decide",
                List.of(MemoryRead.latest(MemoryId.DECISIONS), MemoryRead.all(MemoryId.PRIOR_QA)),
                ContextBudget.unbounded()).userMessage();

        assertThat(assembled).isEqualTo("""
                ## Memory: decisions
                second verdict

                ## Memory: prior-qa
                Q: scope? A: billing only

                Q: currency? A: EUR

                now decide""");
    }

    @Test
    void hiddenEntriesAreNeverShown() {
        post(MemoryId.PRIOR_QA, "Q: scope? A: billing only");
        post(MemoryId.PRIOR_QA, "Q: currency? (open)");
        post(MemoryId.DECISIONS, "superseded verdict");
        this.memory.hide(WORK, this.memory.head(WORK), 1);
        this.memory.hide(WORK, this.memory.head(WORK), 3);

        String assembled = plan("now decide",
                List.of(MemoryRead.latest(MemoryId.DECISIONS), MemoryRead.all(MemoryId.PRIOR_QA)),
                ContextBudget.unbounded()).userMessage();

        assertThat(assembled).isEqualTo("## Memory: prior-qa\nQ: currency? (open)\n\nnow decide");
    }

    @Test
    void anAllReadOfAProjectedSliceShowsTheCurrentAnswersAndNamesTheReplacedOnes() {
        post(MemoryId.PRIOR_QA, "Q: currency? A: EUR");
        post(MemoryId.PRIOR_QA, "Q: scope? A: billing only");
        post(MemoryId.PRIOR_QA, "Q: currency? A: USD");
        new SessionProjector(this.memory, JsonFixtures.codec(), text -> text.startsWith("Q:") ? 100 : 1,
                new CompactSettings(List.of(MemoryId.PRIOR_QA), 20, 20)).compact(WORK);
        post(MemoryId.PRIOR_QA, "Q: region? A: eu-west-1");

        ContextPlan plan = plan("now decide", List.of(MemoryRead.all(MemoryId.PRIOR_QA)), ContextBudget.unbounded());

        assertThat(plan.userMessage()).isEqualTo("""
                ## Memory: prior-qa
                Q: scope? A: billing only

                Q: currency? A: USD

                %s e1 by e3.

                Q: region? A: eu-west-1

                now decide""".formatted(SessionReducer.NARRATIVE_HEADING));
        assertThat(plan.included()).containsExactly("e5", "e4", "e3", "e2");
        assertThat(this.memory.history(WORK)).noneMatch(MemoryEntry::hidden);
    }

    @Test
    void blankEntriesAddNoHeading() {
        post(MemoryId.REQUIREMENTS, "   ");

        assertThat(plan("task", List.of(MemoryRead.all(MemoryId.REQUIREMENTS)), ContextBudget.unbounded())
                .userMessage()).isEqualTo("task");
    }

    /**
     * With no selector choice, the {@link ContextPlan} falls back to the newest entries that fit,
     * shows them oldest first, names the rest in an omitted-memory note, and keeps its estimate
     * within the budget.
     */
    @Test
    void whenMemoryOverflowsTheNewestEntriesAreKeptAndTheRestAreNamed() {
        for (int i = 1; i <= 6; i++) {
            post(MemoryId.PRIOR_QA, "answer number " + i + " " + "x".repeat(80));
        }
        ContextBudget budget = new ContextBudget(490, 0, 0);

        ContextPlan plan = plan("task", List.of(MemoryRead.all(MemoryId.PRIOR_QA)), budget);

        assertThat(plan.outcome()).isEqualTo(ContextPlan.Outcome.FALLBACK);
        assertThat(plan.included()).as("newest first").containsExactly("e6", "e5", "e4");
        assertThat(plan.omitted()).containsExactly("e3", "e2", "e1");
        assertThat(plan.userMessage())
                .contains("answer number 4", "answer number 5", "answer number 6")
                .doesNotContain("answer number 3")
                .contains("## Omitted memory\nLeft out to fit the context window: prior-qa e3, e2, e1.")
                .endsWith("task");
        assertThat(plan.userMessage().indexOf("answer number 4"))
                .as("kept entries are still shown oldest first")
                .isLessThan(plan.userMessage().indexOf("answer number 6"));
        assertThat(plan.estimatedTokens()).isLessThanOrEqualTo(budget.usable());
    }

    @Test
    void anOldestFirstReadKeepsItsOldestEntries() {
        for (int i = 1; i <= 4; i++) {
            post(MemoryId.PRIOR_QA, "answer " + i + " " + "x".repeat(80));
        }

        ContextPlan plan = plan("task",
                List.of(MemoryRead.all(MemoryId.PRIOR_QA).withOrder(ReadOrder.OLDEST_FIRST)),
                new ContextBudget(300, 0, 0));

        assertThat(plan.included()).containsExactly("e1", "e2");
    }

    @Test
    void requiredMemoryGoesInFirstAndOptionalMemoryIsCutFirst() {
        post(MemoryId.REQUIREMENTS, "R".repeat(100));
        post(MemoryId.DECISIONS, "D".repeat(50));
        post(MemoryId.PRIOR_QA, "Q".repeat(150));

        ContextPlan plan = plan("task", List.of(
                MemoryRead.all(MemoryId.PRIOR_QA).withPriority(ReadPriority.OPTIONAL),
                MemoryRead.latest(MemoryId.DECISIONS),
                MemoryRead.latest(MemoryId.REQUIREMENTS).withPriority(ReadPriority.REQUIRED)),
                new ContextBudget(300, 0, 0));

        assertThat(plan.included()).containsExactly("e1", "e2");
        assertThat(plan.omitted()).containsExactly("e3");
        assertThat(plan.userMessage()).as("sections keep pack order whatever their priority")
                .startsWith("## Memory: decisions\n")
                .contains("## Memory: requirements\n");
    }

    @Test
    void requiredMemoryThatCannotFitFailsTheStepInsteadOfBeingCut() {
        post(MemoryId.REQUIREMENTS, "R".repeat(500));

        assertThatThrownBy(() -> plan("task",
                List.of(MemoryRead.latest(MemoryId.REQUIREMENTS).withPriority(ReadPriority.REQUIRED)),
                new ContextBudget(300, 0, 0)))
                .isInstanceOfSatisfying(StepFailureException.class, ex -> {
                    assertThat(ex.failure()).isInstanceOf(StepFailure.Fatal.class);
                    assertThat(ex.failure().reason()).isEqualTo("context-budget");
                    assertThat(ex.getMessage()).doesNotContain("RRR");
                });
    }

    @Test
    void aTaskThatAloneOverflowsTheBudgetFails() {
        assertThatThrownBy(() -> plan("t".repeat(200), List.of(), new ContextBudget(300, 100, 50)))
                .isInstanceOfSatisfying(StepFailureException.class,
                        ex -> assertThat(ex.failure().reason()).isEqualTo("context-budget"));
    }

    @Test
    void theSelectorIsAskedOnlyWhenMemoryOverflows() {
        post(MemoryId.PRIOR_QA, "short");
        List<List<String>> asked = new ArrayList<>();
        ContextPlanner watched = new ContextPlanner(CHARS, (agent, task, candidates, room) -> {
            asked.add(candidates.stream().map(ContextCandidate::id).toList());
            return Optional.empty();
        });

        ContextPlan plan = watched.plan(request("task", List.of(MemoryRead.all(MemoryId.PRIOR_QA)),
                ContextBudget.unbounded()));

        assertThat(plan.outcome()).isEqualTo(ContextPlan.Outcome.FIT);
        assertThat(asked).isEmpty();
    }

    @Test
    void anAcceptableSelectionIsUsed() {
        overflowingQa();
        ContextPlanner selecting = new ContextPlanner(CHARS,
                (agent, task, candidates, room) -> Optional.of(new ContextSelection(List.of("e1"), 0.9, "oldest matters")));

        ContextPlan plan = selecting.plan(overflowRequest());

        assertThat(plan.outcome()).isEqualTo(ContextPlan.Outcome.SELECTED);
        assertThat(plan.included()).containsExactly("e1");
        assertThat(plan.selection().reason()).isEqualTo("oldest matters");
    }

    /**
     * A {@link ContextSelection} that names an unknown or repeated entry, is not more than
     * {@link ContextSelection#MIN_CONFIDENCE} sure, or does not fit falls back to the deterministic
     * fill.
     */
    @Test
    void aSelectionThatNamesAnUnknownEntryIsTooUnsureOrDoesNotFitFallsBack() {
        overflowingQa();
        for (ContextSelection bad : List.of(new ContextSelection(List.of("e1", "e99"), 0.9, "invented"),
                new ContextSelection(List.of("e1"), 0.6, "unsure"),
                new ContextSelection(List.of("e1", "e2", "e3", "e4", "e5", "e6"), 0.95, "everything"),
                new ContextSelection(List.of("e1", "e1"), 0.9, "twice"))) {
            ContextPlanner selecting = new ContextPlanner(CHARS, (agent, task, candidates, room) -> Optional.of(bad));

            ContextPlan plan = selecting.plan(overflowRequest());

            assertThat(plan.outcome()).as(bad.reason()).isEqualTo(ContextPlan.Outcome.FALLBACK);
            assertThat(plan.included()).as(bad.reason()).containsExactly("e6", "e5", "e4");
        }
    }

    @Test
    void aRetryReusesItsEarlierSelectionWhileTheCandidatesAreUnchanged() {
        overflowingQa();
        ContextPlan first = new ContextPlanner(CHARS,
                (agent, task, candidates, room) -> Optional.of(new ContextSelection(List.of("e2"), 0.8, "first")))
                .plan(overflowRequest());
        ContextPlanner refusingToAsk = new ContextPlanner(CHARS, (agent, task, candidates, room) -> {
            throw new AssertionError("a matching fingerprint must not ask the selector again");
        });

        ContextPlan retry = refusingToAsk.plan(overflowRequest().withPrior(first.selection(), first.fingerprint()));

        assertThat(retry.included()).containsExactly("e2");
        assertThat(retry.fingerprint()).isEqualTo(first.fingerprint());

        post(MemoryId.PRIOR_QA, "a new answer " + "z".repeat(80));
        ContextPlan changed = this.planner.plan(overflowRequest().withPrior(first.selection(), first.fingerprint()));
        assertThat(changed.fingerprint()).as("new memory makes a new competition").isNotEqualTo(first.fingerprint());
        assertThat(changed.outcome()).isEqualTo(ContextPlan.Outcome.FALLBACK);
    }

    /**
     * The note from {@link ContextRequest#withRetryNote} follows the task under
     * {@code ## Previous attempt}, counts as task tokens, and leaves the fingerprint unchanged.
     */
    @Test
    void aRetryNoteClosesThePromptCountsAgainstTheBudgetAndKeepsTheFingerprint() {
        overflowingQa();
        ContextPlan first = this.planner.plan(overflowRequest());

        ContextPlan retry = this.planner.plan(overflowRequest().withRetryNote("Answer more briefly."));

        assertThat(retry.userMessage()).endsWith("task\n\n## Previous attempt\nAnswer more briefly.");
        assertThat(retry.taskTokens()).isEqualTo("task\n\n## Previous attempt\nAnswer more briefly.".length());
        assertThat(retry.fingerprint()).isEqualTo(first.fingerprint());
    }

    @Test
    void theNoteOffersTheBoardToolsOnlyToAgentsThatHaveThem() {
        overflowingQa();

        assertThat(this.planner.plan(overflowRequest()).userMessage()).doesNotContain("boardGet");
        assertThat(this.planner.plan(overflowRequest().withBoardTools(true)).userMessage()).contains("boardGet");
    }

    @Test
    void sectionsFollowTheOrderTheCandidatesWereGatheredIn() {
        post(MemoryId.REQUIREMENTS, "Must do X.");
        ContextCandidate convention = new ContextCandidate("p1", "long-term", "Prices are in EUR.",
                ReadPriority.PREFERRED, 1, 20);
        ContextRequest board = request("task", List.of(MemoryRead.latest(MemoryId.REQUIREMENTS)),
                ContextBudget.unbounded());
        List<ContextCandidate> gathered = new ArrayList<>(board.candidates());
        gathered.add(convention);

        ContextPlan plan = this.planner.plan(board.withMemory(gathered, null, 0));

        assertThat(plan.userMessage()).isEqualTo(
                "## Memory: requirements\nMust do X.\n\n## Memory: long-term\nPrices are in EUR.\n\ntask");
    }

    /**
     * A {@link ContextCandidate}'s summary is its first non-blank line cut to
     * {@code SUMMARY_LENGTH} characters, and its string form leaves the text out.
     */
    @Test
    void aCandidateSummaryIsItsFirstLineCutShortAndItsStringFormHidesTheText() {
        ContextCandidate candidate = new ContextCandidate("e1", "prior-qa", "\n  Q: " + "long ".repeat(40) + "\nA: x",
                ReadPriority.PREFERRED, 1, 10);

        assertThat(candidate.summary()).startsWith("Q: long").hasSize(ContextCandidate.SUMMARY_LENGTH);
        assertThat(candidate.toString()).doesNotContain("long");
    }

    private void overflowingQa() {
        for (int i = 1; i <= 6; i++) {
            post(MemoryId.PRIOR_QA, "answer number " + i + " " + "x".repeat(80));
        }
    }

    private ContextRequest overflowRequest() {
        return request("task", List.of(MemoryRead.all(MemoryId.PRIOR_QA)), new ContextBudget(490, 0, 0));
    }

    private ContextPlan plan(String task, List<MemoryRead> reads, ContextBudget budget) {
        return this.planner.plan(request(task, reads, budget));
    }

    /** A request for what {@code reads} draw from the board now. */
    private ContextRequest request(String task, List<MemoryRead> reads, ContextBudget budget) {
        AgentSpec<String, String> spec = AgentSpec.of(AGENT, String.class, String.class)
                .modelRole(ModelRole.DECISION)
                .systemPrompt("You plan.")
                .reads(reads.toArray(MemoryRead[]::new))
                .userMessage(input -> input)
                .build();
        List<ContextCandidate> candidates = new BoardCandidates()
                .offer(new MemoryQuery(spec, task, WORK, this.memory.head(WORK), List.of(), this.board, CHARS))
                .candidates().stream()
                .map(OfferedCandidate::candidate)
                .toList();
        return ContextRequest.of(AGENT, task, candidates, budget);
    }

    private void post(MemoryId slice, String text) {
        this.memory.append(WORK, this.memory.head(WORK), Producer.source("requirements-fetcher"),
                List.of(new NewEntry(slice, "String", text)));
    }
}
