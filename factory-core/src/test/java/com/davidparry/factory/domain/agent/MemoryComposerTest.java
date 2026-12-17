package com.davidparry.factory.domain.agent;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.adapter.memory.InMemoryPropositionRepository;
import com.davidparry.factory.domain.agent.CandidateTraits.Effect;
import com.davidparry.factory.domain.agent.CandidateTraits.Lifecycle;
import com.davidparry.factory.domain.agent.MemoryPackManifest.Omission;
import com.davidparry.factory.domain.longterm.KnowledgeType;
import com.davidparry.factory.domain.longterm.LongTermMemory;
import com.davidparry.factory.domain.longterm.LongTermReference;
import com.davidparry.factory.domain.longterm.LongTermSettings;
import com.davidparry.factory.domain.longterm.Proposition;
import com.davidparry.factory.domain.longterm.PropositionQuery;
import com.davidparry.factory.domain.memory.CompactSettings;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryRead;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.ReadPriority;
import com.davidparry.factory.domain.memory.SessionProjector;
import com.davidparry.factory.domain.memory.SessionView;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.model.ContextBudget;
import com.davidparry.factory.domain.model.TokenEstimator;
import com.davidparry.factory.testsupport.JsonFixtures;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

class MemoryComposerTest {

    private static final WorkId WORK = new WorkId("w");

    private static final AgentId AGENT = new AgentId("probe");

    private static final ContextId BILLING = new ContextId("product:billing");

    private static final LongTermReference ANSWERS = new LongTermReference("this product's conventions",
            EnumSet.of(KnowledgeType.PROCEDURAL), 0.5, PropositionQuery.Order.IMPORTANCE, 5, false);

    /** One token per character keeps the arithmetic in these tests readable. */
    private static final TokenEstimator CHARS = String::length;

    private final InMemoryMemoryStore memory = new InMemoryMemoryStore(Clock.systemUTC());

    private final SessionView board = new SessionView(this.memory, JsonFixtures.codec());

    private final Clock clock = Clock.fixed(Instant.parse("2026-10-01T00:00:00Z"), ZoneOffset.UTC);

    private final InMemoryPropositionRepository propositions = new InMemoryPropositionRepository();

    private final LongTermMemory longTerm = new LongTermMemory(this.propositions, this.clock,
            LongTermSettings.defaults());

    private final MemoryComposer composer = MemoryComposer.standard(this.longTerm, List.of(), ManifestPolicy.none(),
            MemoryRollout.none());

    private final ContextPlanner planner = new ContextPlanner(CHARS, MemorySelector.none());

    /** The board competes first and facts after it, and the manifest records what the call was given. */
    @Test
    void theBoardThenFactsCompeteAndTheManifestNamesWhatWasChosen() {
        post(MemoryId.REQUIREMENTS, "Must do X.");
        Proposition fact = save("Prices are in EUR.");

        MemoryPack pack = compose(this.composer, spec(MemoryRead.latest(MemoryId.REQUIREMENTS)), "task",
                ContextBudget.unbounded());

        ContextPlan plan = pack.plan();
        assertThat(plan.userMessage()).isEqualTo(
                "## Memory: requirements\nMust do X.\n\n## Memory: long-term\nPrices are in EUR.\n\ntask");
        assertThat(pack.manifest()).isEqualTo(MemoryPackManifest.of(1, 0, null, List.of("e1", "p" + fact.id()),
                List.of(), plan.memoryBudget(), plan.memoryTokens()));
    }

    /** An entry that only repeats the task, such as the requirements a step was handed, is left out and named. */
    @Test
    void anEntryThatOnlyRepeatsTheTaskIsLeftOutAndNamed() {
        post(MemoryId.REQUIREMENTS, "  Must do X. AC-1: X happens.\n");
        post(MemoryId.DECISIONS, "previous READY");

        MemoryPack pack = compose(this.composer, spec(
                MemoryRead.latest(MemoryId.REQUIREMENTS).withPriority(ReadPriority.REQUIRED),
                MemoryRead.latest(MemoryId.DECISIONS)), "Must do X. AC-1: X happens.", ContextBudget.unbounded());

        assertThat(pack.plan().userMessage()).isEqualTo(
                "## Memory: decisions\nprevious READY\n\nMust do X. AC-1: X happens.");
        assertThat(pack.plan().included()).containsExactly("e2");
        assertThat(pack.plan().omitted()).as("it never competed for room").isEmpty();
        assertThat(pack.manifest().omitted()).containsExactly(new Omission("e1", OmissionReason.REPEATS_TASK));
    }

    @Test
    void aFactThatRepeatsABoardEntryIsLeftOutAndNamed() {
        post(MemoryId.PRIOR_QA, "Q: currency? A: EUR");
        Proposition copy = save("Q: currency? A: EUR");
        Proposition other = save("Q: scope? A: billing");

        MemoryPack pack = compose(this.composer, spec(MemoryRead.all(MemoryId.PRIOR_QA)), "task",
                ContextBudget.unbounded());

        assertThat(pack.plan().included()).containsExactly("e1", "p" + other.id());
        assertThat(pack.plan().userMessage()).isEqualTo("## Memory: prior-qa\nQ: currency? A: EUR\n\n"
                + "## Memory: long-term\nQ: scope? A: billing\n\ntask");
        assertThat(pack.manifest().omitted())
                .containsExactly(new Omission("p" + copy.id(), OmissionReason.REPEATS_MEMORY));
    }

    /** Two board entries are two records, so both are shown; any other source shows a text once. */
    @Test
    void theBoardKeepsItsRepeatsAndAnyOtherSourceShowsATextOnce() {
        post(MemoryId.PRIOR_QA, "Q: currency? A: EUR");
        post(MemoryId.PRIOR_QA, "Q: currency? A: EUR");
        CandidateSource twice = query -> CandidateOffer.of(List.of(offered("x1", "Prices are in EUR."),
                offered("x2", "Prices are in EUR.")));
        MemoryComposer composer = new MemoryComposer(List.of(new BoardCandidates(), twice), new EligibilityPolicy(),
                ManifestPolicy.none());

        MemoryPack pack = compose(composer, spec(MemoryRead.all(MemoryId.PRIOR_QA)), "task",
                ContextBudget.unbounded());

        assertThat(pack.plan().included()).containsExactly("e2", "e1", "x1");
        assertThat(pack.manifest().omitted()).containsExactly(new Omission("x2", OmissionReason.REPEATS_MEMORY));
    }

    /** The eligibility rules come before the repeat check, so a refused memory cannot hide an eligible one. */
    @Test
    void anIneligibleCandidateIsLeftOutForItsReasonAndCannotHideALaterRepeat() {
        CandidateSource retired = query -> CandidateOffer.of(List.of(new OfferedCandidate(
                candidate("a1", "Prices are in USD."),
                new CandidateTraits(null, Lifecycle.RETIRED, Effect.RESPONSE_CONTEXT, null))));
        CandidateSource current = query -> CandidateOffer.of(List.of(offered("b1", "Prices are in USD.")));
        MemoryComposer composer = new MemoryComposer(List.of(retired, current), new EligibilityPolicy(),
                ManifestPolicy.none());

        MemoryPack pack = compose(composer, spec(), "task", ContextBudget.unbounded());

        assertThat(pack.plan().included()).containsExactly("b1");
        assertThat(pack.manifest().omitted()).containsExactly(new Omission("a1", OmissionReason.RETIRED));
    }

    /**
     * What a staged block offers waits for the rollout to name the agent: until then the prompt is
     * the one the agent had and the manifest names each memory as shadow, after any reason it would
     * be left out anyway; once named, they compete like any other memory.
     */
    @Test
    void aStagedBlocksMemoriesAreShadowUntilTheRolloutNamesTheAgent() {
        post(MemoryId.REQUIREMENTS, "Must do X.");
        CandidateSource staged = query -> CandidateOffer.of(List.of(offered("h1", "Ask which currency."),
                offered("h2", "Must do X."), new OfferedCandidate(candidate("h3", "Ask nothing."),
                        new CandidateTraits(null, Lifecycle.RETIRED, Effect.RESPONSE_CONTEXT, null))))
                .withStaged(true);
        List<CandidateSource> sources = List.of(new BoardCandidates(), staged);
        AgentSpec<String, String> spec = spec(MemoryRead.latest(MemoryId.REQUIREMENTS));

        MemoryPack held = compose(new MemoryComposer(sources, new EligibilityPolicy(), ManifestPolicy.none(),
                new MemoryRollout(Set.of(new AgentId("other")))), spec, "task", ContextBudget.unbounded());
        MemoryPack live = compose(new MemoryComposer(sources, new EligibilityPolicy(), ManifestPolicy.none(),
                new MemoryRollout(Set.of(AGENT))), spec, "task", ContextBudget.unbounded());

        assertThat(held.plan().userMessage()).isEqualTo("## Memory: requirements\nMust do X.\n\ntask");
        assertThat(held.manifest().omitted()).containsExactly(new Omission("h1", OmissionReason.SHADOW),
                new Omission("h2", OmissionReason.REPEATS_MEMORY), new Omission("h3", OmissionReason.RETIRED));
        assertThat(live.plan().included()).containsExactly("e1", "h1");
        assertThat(live.manifest().omitted()).containsExactly(new Omission("h2", OmissionReason.REPEATS_MEMORY),
                new Omission("h3", OmissionReason.RETIRED));
        assertThat(MemoryRollout.none().live(AGENT)).isFalse();
    }

    @Test
    void whatTheBudgetCannotHoldIsNamedAsLeftOutToFitTheWindow() {
        for (int i = 1; i <= 6; i++) {
            post(MemoryId.PRIOR_QA, "answer number " + i + " " + "x".repeat(80));
        }

        MemoryPack pack = compose(this.composer, spec(MemoryRead.all(MemoryId.PRIOR_QA)), "task",
                new ContextBudget(490, 0, 0));

        assertThat(pack.plan().included()).containsExactly("e6", "e5", "e4");
        assertThat(pack.manifest().selected()).isEqualTo(pack.plan().included());
        assertThat(pack.manifest().omitted()).containsExactly(new Omission("e3", OmissionReason.CONTEXT_BUDGET),
                new Omission("e2", OmissionReason.CONTEXT_BUDGET), new Omission("e1", OmissionReason.CONTEXT_BUDGET));
        assertThat(pack.manifest().budgetTokens()).isEqualTo(490 - "task".length());
    }

    /**
     * The agent's profile revision and the generation of the projection its board was read through
     * join the fingerprint, so a retry under another profile or projection chooses afresh, and both
     * are in the manifest.
     */
    @Test
    void theProfileRevisionAndTheProjectionGenerationReachTheFingerprintAndTheManifest() {
        post(MemoryId.PRIOR_QA, "Q: currency? A: EUR");
        post(MemoryId.PRIOR_QA, "Q: scope? A: billing only");
        post(MemoryId.PRIOR_QA, "Q: currency? A: USD");
        new SessionProjector(this.memory, JsonFixtures.codec(), text -> text.startsWith("Q:") ? 100 : 1,
                new CompactSettings(List.of(MemoryId.PRIOR_QA), 20, 20)).compact(WORK);
        CompiledProfile profile = new CompiledProfile(List.of(
                new ProfileRule("cite", RuleKind.REQUIRED_PROCEDURE, "Cite every criterion.", null, null)));
        AgentSpec<String, String> spec = AgentSpec.compose(new AgentPack(AGENT, ModelRole.DECISION, "You are a probe.",
                List.of(), List.of(), List.of(MemoryRead.all(MemoryId.PRIOR_QA)), List.of(), null, null, null, null,
                null, null, null, profile), AgentBinding.of(AGENT, String.class, String.class, input -> input));
        List<ContextCandidate> drawn = new BoardCandidates().offer(query(spec, "task")).candidates().stream()
                .map(OfferedCandidate::candidate).toList();
        ContextRequest plain = ContextRequest.of(AGENT, "task", drawn, ContextBudget.unbounded());

        MemoryPack pack = compose(this.composer, spec, "task", ContextBudget.unbounded());

        assertThat(pack.manifest().sessionGeneration()).isEqualTo(4);
        assertThat(pack.manifest().profileRevision()).isEqualTo(profile.revision());
        assertThat(pack.plan().fingerprint())
                .isEqualTo(this.planner.plan(plain.withMemory(drawn, profile.revision(), 4)).fingerprint())
                .isNotEqualTo(this.planner.plan(plain).fingerprint());
    }

    @Test
    void standardAsksTheBoardThenFactsThenTheSourcesAModuleAdds() {
        post(MemoryId.REQUIREMENTS, "Must do X.");
        Proposition fact = save("Prices are in EUR.");
        CandidateSource extra = query -> CandidateOffer.of(List.of(offered("x1", "Refunds take five days.")));

        MemoryPack pack = compose(MemoryComposer.standard(this.longTerm, List.of(extra), ManifestPolicy.none(),
                MemoryRollout.none()),
                spec(MemoryRead.latest(MemoryId.REQUIREMENTS)), "task", ContextBudget.unbounded());

        assertThat(pack.plan().included()).containsExactly("e1", "p" + fact.id(), "x1");
    }

    /** Every source hears which candidates an answered call was shown; one that keeps no record ignores it. */
    @Test
    void shownTellsEverySourceWhatAnAnsweredCallWasShown() {
        Recording first = new Recording();
        Recording second = new Recording();
        CandidateSource silent = query -> CandidateOffer.none();
        List<String> shown = new ArrayList<>(List.of("e1", "p2"));

        new MemoryComposer(List.of(first, silent, second), new EligibilityPolicy(), ManifestPolicy.none()).shown(shown);
        shown.clear();

        assertThat(first.told).containsExactly(List.of("e1", "p2"));
        assertThat(second.told).containsExactly(List.of("e1", "p2"));
        assertThat(silent.keepsRepeats()).isFalse();
    }

    /** By default an attempt is recorded as it always was; the setting has it name its pack's manifest. */
    @Test
    void anAttemptKeepsWhatTheManifestPolicyKeepsOfItsPack() {
        post(MemoryId.REQUIREMENTS, "Must do X.");
        MemoryPack pack = compose(this.composer, spec(MemoryRead.latest(MemoryId.REQUIREMENTS)), "task",
                ContextBudget.unbounded());
        AttemptReport unnamed = AttemptContext.first(new StepKey("probe#1")).report();
        AttemptReport named = AttemptContext.first(new StepKey("probe#1")).report();

        this.composer.record(unnamed, pack);
        MemoryComposer.standard(this.longTerm, List.of(), ManifestPolicy.onAttempt(), MemoryRollout.none())
                .record(named, pack);

        assertThat(unnamed.pack()).isNull();
        assertThat(named.pack()).isEqualTo(pack.manifest());
    }

    @Test
    void aComposerNeedsItsPoliciesAndAPackItsQueryFrameAndPlanner() {
        MemoryQuery query = query(spec(), "task");
        ContextRequest frame = ContextRequest.of(AGENT, "task", List.of(), ContextBudget.unbounded());

        assertThatNullPointerException()
                .isThrownBy(() -> new MemoryComposer(List.of(), null, ManifestPolicy.none()))
                .withMessage("eligibility");
        assertThatNullPointerException().isThrownBy(() -> new MemoryComposer(List.of(), new EligibilityPolicy(), null))
                .withMessage("manifests");
        assertThatNullPointerException()
                .isThrownBy(() -> new MemoryComposer(List.of(), new EligibilityPolicy(), ManifestPolicy.none(), null))
                .withMessage("rollout");
        assertThatNullPointerException().isThrownBy(() -> this.composer.compose(null, frame, this.planner))
                .withMessage("query");
        assertThatNullPointerException().isThrownBy(() -> this.composer.compose(query, null, this.planner))
                .withMessage("frame");
        assertThatNullPointerException().isThrownBy(() -> this.composer.compose(query, frame, null))
                .withMessage("planner");
        assertThatNullPointerException().isThrownBy(() -> new MemoryPack(null, null)).withMessage("plan");
        assertThatNullPointerException().isThrownBy(() -> new OfferedCandidate(null, CandidateTraits.board()))
                .withMessage("candidate");
        assertThatNullPointerException().isThrownBy(() -> new OfferedCandidate(candidate("x1", "text"), null))
                .withMessage("traits");
    }

    @Test
    void anOfferIsReadAtASessionGenerationThatIsABoardSequence() {
        assertThat(CandidateOffer.none()).isEqualTo(new CandidateOffer(List.of(), 0, false));
        assertThat(CandidateOffer.none().withStaged(true)).isEqualTo(new CandidateOffer(List.of(), 0, true));
        assertThatIllegalArgumentException().isThrownBy(() -> new CandidateOffer(List.of(), -1))
                .withMessage("A session generation is a board sequence, not -1");
    }

    private MemoryPack compose(MemoryComposer composer, AgentSpec<?, ?> spec, String task, ContextBudget budget) {
        return composer.compose(query(spec, task), ContextRequest.of(AGENT, task, List.of(), budget), this.planner);
    }

    private MemoryQuery query(AgentSpec<?, ?> spec, String task) {
        return new MemoryQuery(spec, task, WORK, this.memory.head(WORK), List.of(BILLING), this.board, CHARS);
    }

    private static AgentSpec<String, String> spec(MemoryRead... reads) {
        return AgentSpec.of(AGENT, String.class, String.class)
                .modelRole(ModelRole.DECISION)
                .systemPrompt("You are a probe.")
                .reads(reads)
                .longTerm(ANSWERS)
                .userMessage(input -> input)
                .build();
    }

    private static OfferedCandidate offered(String id, String text) {
        return new OfferedCandidate(candidate(id, text), CandidateTraits.board());
    }

    private static ContextCandidate candidate(String id, String text) {
        return new ContextCandidate(id, "extra", text, ReadPriority.OPTIONAL, 0, text.length() + 2);
    }

    private Proposition save(String text) {
        return this.propositions.save(Proposition.stated(BILLING, "s:" + text, text, KnowledgeType.PROCEDURAL, 1.0, 0.8,
                0, false, null, "human:human", this.clock.instant()));
    }

    private void post(MemoryId slice, String text) {
        this.memory.append(WORK, this.memory.head(WORK), Producer.source("requirements-fetcher"),
                List.of(new NewEntry(slice, "String", text)));
    }

    private static final class Recording implements CandidateSource {

        private final List<Collection<String>> told = new ArrayList<>();

        @Override
        public CandidateOffer offer(MemoryQuery query) {
            return CandidateOffer.none();
        }

        @Override
        public void shown(Collection<String> ids) {
            this.told.add(ids);
        }
    }
}
