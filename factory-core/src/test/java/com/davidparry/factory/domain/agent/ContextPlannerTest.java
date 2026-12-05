package com.davidparry.factory.domain.agent;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryRead;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.ReadOrder;
import com.davidparry.factory.domain.memory.ReadPriority;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.model.ContextBudget;
import com.davidparry.factory.domain.model.TokenEstimator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ContextPlannerTest {

    private static final WorkId WORK = new WorkId("w");

    private static final AgentId AGENT = new AgentId("probe");

    /** One token per character keeps the arithmetic in these tests readable. */
    private static final TokenEstimator CHARS = text -> text == null ? 0 : text.length();

    private final InMemoryMemoryStore memory = new InMemoryMemoryStore(Clock.systemUTC());

    private final ContextPlanner planner = new ContextPlanner(CHARS, MemorySelector.none());

    @Test
    void aPlannerWithoutASelectorPlansAsOneThatNeverChooses() {
        post(MemoryId.REQUIREMENTS, "Must do X.");
        ContextRequest request = ContextRequest.of(AGENT, "task", List.of(MemoryRead.latest(MemoryId.REQUIREMENTS)),
                this.memory, WORK, ContextBudget.unbounded());

        assertThat(new ContextPlanner(CHARS, null).plan(request)).isEqualTo(this.planner.plan(request));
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

        ContextPlan plan = watched.plan(ContextRequest.of(AGENT, "task", List.of(MemoryRead.all(MemoryId.PRIOR_QA)),
                this.memory, WORK, ContextBudget.unbounded()));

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

    @Test
    void anEntryThatOnlyRepeatsTheTaskIsLeftOut() {
        post(MemoryId.REQUIREMENTS, "  Must do X. AC-1: X happens.\n");
        post(MemoryId.DECISIONS, "previous READY");

        ContextPlan plan = plan("Must do X. AC-1: X happens.", List.of(
                MemoryRead.latest(MemoryId.REQUIREMENTS).withPriority(ReadPriority.REQUIRED),
                MemoryRead.latest(MemoryId.DECISIONS)), ContextBudget.unbounded());

        assertThat(plan.userMessage()).isEqualTo(
                "## Memory: decisions\nprevious READY\n\nMust do X. AC-1: X happens.");
        assertThat(plan.included()).containsExactly("e2");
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
    void extraCandidatesFollowTheBoardsSections() {
        post(MemoryId.REQUIREMENTS, "Must do X.");
        ContextCandidate convention = new ContextCandidate("p1", "long-term", "Prices are in EUR.",
                ReadPriority.PREFERRED, 1, 20);

        ContextPlan plan = this.planner.plan(ContextRequest.of(AGENT, "task",
                List.of(MemoryRead.latest(MemoryId.REQUIREMENTS)), this.memory, WORK, ContextBudget.unbounded())
                .withExtra(List.of(convention)));

        assertThat(plan.userMessage()).isEqualTo(
                "## Memory: requirements\nMust do X.\n\n## Memory: long-term\nPrices are in EUR.\n\ntask");
    }

    @Test
    void anExtraCandidateThatRepeatsABoardEntryIsLeftOut() {
        post(MemoryId.PRIOR_QA, "Q: currency? A: EUR");
        ContextCandidate copy = new ContextCandidate("p1", "long-term", "Q: currency? A: EUR", ReadPriority.OPTIONAL, 1,
                20);
        ContextCandidate other = new ContextCandidate("p2", "long-term", "Q: scope? A: billing", ReadPriority.OPTIONAL,
                2, 20);

        ContextPlan plan = this.planner.plan(ContextRequest.of(AGENT, "task", List.of(MemoryRead.all(MemoryId.PRIOR_QA)),
                this.memory, WORK, ContextBudget.unbounded()).withExtra(List.of(copy, other)));

        assertThat(plan.included()).containsExactly("e1", "p2");
        assertThat(plan.userMessage()).isEqualTo("## Memory: prior-qa\nQ: currency? A: EUR\n\n"
                + "## Memory: long-term\nQ: scope? A: billing\n\ntask");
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
        return ContextRequest.of(AGENT, "task", List.of(MemoryRead.all(MemoryId.PRIOR_QA)), this.memory, WORK,
                new ContextBudget(490, 0, 0));
    }

    private ContextPlan plan(String task, List<MemoryRead> reads, ContextBudget budget) {
        return this.planner.plan(ContextRequest.of(AGENT, task, reads, this.memory, WORK, budget));
    }

    private void post(MemoryId slice, String text) {
        this.memory.append(WORK, this.memory.head(WORK), Producer.source("requirements-fetcher"),
                List.of(new NewEntry(slice, "String", text)));
    }
}
