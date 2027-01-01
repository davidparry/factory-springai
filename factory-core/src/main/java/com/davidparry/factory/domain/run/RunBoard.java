package com.davidparry.factory.domain.run;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.Set;
import java.util.function.Supplier;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AttemptContext;
import com.davidparry.factory.domain.agent.HumanOutcome;
import com.davidparry.factory.domain.agent.StepAttempt;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.agent.StepHistory;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.delivery.RequirementRevision;
import com.davidparry.factory.domain.memory.BoardView;
import com.davidparry.factory.domain.memory.ContextEntry;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.ContextLineage;
import com.davidparry.factory.domain.memory.MemoryCodec;
import com.davidparry.factory.domain.memory.MemoryConflictException;
import com.davidparry.factory.domain.memory.MemoryEntry;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;

/**
 * A run's view of its work's board: the attempts made at each step, the run's status, and the
 * slices a run's next step is chosen from. Writes that do not depend on what the board held, such
 * as a failed attempt's record, are retried at the new head when another writer got there first.
 *
 * <p>A person's decision that sends a step back, {@code proceed} or {@code needs-info}, marks the
 * step: {@link #succeeded} and {@link #history} leave out the attempts made before it, so the step
 * runs again with fresh counts. The attempts stay visible, so the tokens they spent still count.
 */
public final class RunBoard {

    static final int APPEND_TRIES = 5;

    public static final Producer COORDINATOR = Producer.source("run-coordinator");

    private static final Set<String> REQUIREMENT_DEPENDENTS = Set.of(AgentId.DESIGN_COMPONENTS.value(),
            AgentId.DESIGN_RISKS.value(), AgentId.DESIGN_TASK_PLAN.value(), AgentId.TRACEABILITY.value(),
            AgentId.ARCHITECTURE_DESIGN_REVIEW.value(), AgentId.DESIGN_TECHNICAL.value(), AgentId.TESTS_SCENARIOS.value(),
            AgentId.TESTS_UNIT.value(), AgentId.ARCHITECTURE_REVIEW.value(), AgentId.DEVELOPMENT_IMPLEMENT.value(),
            AgentId.DEVELOPMENT_VALIDATE.value(), AgentId.BUILD_CHECK.value(),
            AgentId.ARCHITECTURE_DELIVERY_REVIEW.value(), AgentId.ARCHITECTURE_SELECT.value(),
            AgentId.SECURITY_REVIEW.value() + ".design", AgentId.SECURITY_REVIEW.value() + ".code",
            AgentId.SECURITY_REVIEW.value() + ".acceptance");

    private final MemoryStore memory;

    private final MemoryCodec codec;

    private final WorkId work;

    private final BoardView view;

    public RunBoard(MemoryStore memory, MemoryCodec codec, WorkId work) {
        this.memory = Objects.requireNonNull(memory, "memory");
        this.codec = Objects.requireNonNull(codec, "codec");
        this.work = Objects.requireNonNull(work, "work");
        this.view = new BoardView(memory, codec, work);
    }

    public WorkId work() {
        return this.work;
    }

    /** The client id bound to this work, when a poster named one. */
    public Optional<String> clientId() {
        return new SessionIndex(this.memory).find(this.work.value()).map(SessionIndex.SessionRef::clientId);
    }

    /** Visible slice payloads, one block per entry. This is what a completed run archives. */
    public String snapshot() {
        StringBuilder body = new StringBuilder();
        for (MemoryId slice : List.of(MemoryId.REQUIREMENTS, MemoryId.PRIOR_QA, MemoryId.DECISIONS,
                MemoryId.ATTEMPTS, MemoryId.MEMORY_PACKS, MemoryId.RUN_STATUS, MemoryId.GOVERNANCE,
                MemoryId.HUMAN_REQUESTS, MemoryId.HUMAN_DECISIONS)) {
            for (var entry : this.memory.visible(this.work, slice)) {
                body.append(slice.value()).append('\n').append(entry.payload()).append('\n');
            }
        }
        return body.toString();
    }

    /** The same board, read-only, for code that learns from a run without writing to it. */
    public BoardView view() {
        return this.view;
    }

    /**
     * Every entry ever written to the slice, hidden ones included and the compactor's summaries
     * left out, oldest first. See {@link BoardView#written(MemoryId)}.
     */
    public List<MemoryEntry> written(MemoryId slice) {
        return this.view.written(slice);
    }

    /** Whether {@code producer} has written anything to this board, visible or not. */
    public boolean hasEntriesFrom(Producer producer) {
        return this.view.hasEntriesFrom(producer);
    }

    /** The newest requirements text, if any was posted. */
    public Optional<String> requirements() {
        return this.memory.latest(this.work, MemoryId.REQUIREMENTS).map(MemoryEntry::payload)
                .filter(text -> !text.isBlank());
    }

    /** Every attempt at every step, oldest first. */
    public List<RecordedAttempt> attempts() {
        String type = this.codec.typeOf(StepAttempt.class);
        List<RecordedAttempt> attempts = new ArrayList<>();
        for (MemoryEntry entry : this.memory.visible(this.work, MemoryId.ATTEMPTS)) {
            if (entry.type().equals(type)) {
                attempts.add(new RecordedAttempt(entry, this.codec.decode(entry, StepAttempt.class)));
            }
        }
        return attempts;
    }

    public List<RecordedAttempt> attempts(StepKey step) {
        return attempts().stream().filter(recorded -> recorded.attempt().step().equals(step.value())).toList();
    }

    /** The step's success, unless a person sent the step back after it. */
    public Optional<RecordedAttempt> succeeded(StepKey step) {
        long marker = marker(step, decisions(), revisionSequence());
        return attempts(step).stream()
                .filter(recorded -> recorded.entry().sequence() > marker && recorded.attempt().succeeded())
                .findFirst();
    }

    /** The step's counts since a person last sent it back, numbered on from every attempt it made. */
    public StepHistory history(StepKey step) {
        List<RecordedAttempt> all = attempts(step);
        long marker = marker(step, decisions(), revisionSequence());
        List<StepAttempt> since = all.stream().filter(recorded -> recorded.entry().sequence() > marker)
                .map(RecordedAttempt::attempt).toList();
        return StepHistory.since(since, all.size() - since.size());
    }

    /** The newest success on the board that no person sent back, if any step has succeeded. */
    public Optional<RecordedAttempt> newestSuccess() {
        List<RecordedDecision> decisions = decisions();
        long revision = revisionSequence();
        return attempts().reversed().stream()
                .filter(recorded -> recorded.attempt().succeeded()
                        && recorded.entry().sequence() > marker(new StepKey(recorded.attempt().step()),
                                decisions, revision))
                .findFirst();
    }

    /** The human corrections in the order the catalog received them. */
    public List<RequirementRevision> requirementRevisions() {
        return this.view.all(MemoryId.GOVERNANCE, RequirementRevision.class);
    }

    /** This invalidates only downstream evidence; the old attempts and their costs remain visible. */
    public void recordRevision(RequirementRevision revision) {
        appendAtHead(COORDINATOR, List.of(this.codec.entry(MemoryId.GOVERNANCE, revision)));
    }

    private long revisionSequence() {
        String type = this.codec.typeOf(RequirementRevision.class);
        return this.memory.visible(this.work, MemoryId.GOVERNANCE).reversed().stream()
                .filter(entry -> entry.type().equals(type)).mapToLong(MemoryEntry::sequence).findFirst().orElse(0);
    }

    private static long marker(StepKey step, List<RecordedDecision> decisions, long revision) {
        String key = step.value();
        int separator = key.lastIndexOf('#');
        long rerun = rerunMarker(key, decisions);
        return REQUIREMENT_DEPENDENTS.contains(separator < 0 ? key : key.substring(0, separator))
                ? Math.max(rerun, revision) : rerun;
    }

    /** Every request the run asked a person, oldest first. */
    public List<HumanRequest> humanRequests() {
        String type = this.codec.typeOf(HumanRequest.class);
        return this.memory.visible(this.work, MemoryId.HUMAN_REQUESTS).stream()
                .filter(entry -> entry.type().equals(type))
                .map(entry -> this.codec.decode(entry, HumanRequest.class))
                .toList();
    }

    /** The request with {@code id}, if the run asked it. */
    public Optional<HumanRequest> humanRequest(String id) {
        return humanRequests().stream().filter(request -> request.id().equals(id)).findFirst();
    }

    /**
     * The request's current links, oldest first: every link of its newest issue. A link from before
     * issues were counted is current only while it is the newest.
     */
    public List<HumanLink> currentLinks(String request) {
        List<HumanLink> issued = humanLinks(request);
        if (issued.isEmpty()) {
            return List.of();
        }
        HumanLink newest = issued.getLast();
        return newest.issue() == 0 ? List.of(newest)
                : issued.stream().filter(link -> link.issue() == newest.issue()).toList();
    }

    /** The issue the request's next links belong to: one more than its newest. */
    public int nextIssue(String request) {
        List<HumanLink> issued = humanLinks(request);
        return issued.isEmpty() ? 1 : issued.getLast().issue() + 1;
    }

    /** Every link hash issued for the request, oldest first. */
    public List<String> links(String request) {
        return humanLinks(request).stream().map(HumanLink::hash).toList();
    }

    private List<HumanLink> humanLinks(String request) {
        String type = this.codec.typeOf(HumanLink.class);
        return this.memory.visible(this.work, MemoryId.HUMAN_REQUESTS).stream()
                .filter(entry -> entry.type().equals(type))
                .map(entry -> this.codec.decode(entry, HumanLink.class))
                .filter(link -> link.request().equals(request))
                .toList();
    }

    /** The decision a person made on the request; the first one counts. */
    public Optional<HumanDecision> decision(String request) {
        return decisions().stream().map(RecordedDecision::decision)
                .filter(decision -> decision.request().equals(request)).findFirst();
    }

    /** Whether a step made an attempt after the decision on {@code request}; false while it is undecided. */
    public boolean attemptedSince(String request) {
        OptionalLong decided = decisions().stream().filter(recorded -> recorded.decision().request().equals(request))
                .mapToLong(RecordedDecision::sequence).findFirst();
        return decided.isPresent()
                && attempts().stream().anyMatch(recorded -> recorded.entry().sequence() > decided.getAsLong());
    }

    /** The newest decision that sent {@code step} back, if a person ever did. */
    public Optional<HumanDecision> lastRerun(StepKey step) {
        return decisions().stream().map(RecordedDecision::decision)
                .filter(decision -> decision.step().equals(step.value()) && reruns(decision))
                .reduce((older, newer) -> newer);
    }

    /** How many times a person sent {@code step} back with {@code proceed} or {@code needs-info}. */
    public int reruns(StepKey step) {
        return (int) decisions().stream()
                .filter(recorded -> recorded.decision().step().equals(step.value()) && reruns(recorded.decision()))
                .count();
    }

    /**
     * The time requests have kept the run waiting for a person, up to {@code nowMillis} for one still
     * open. The run's deadline leaves it out.
     */
    public long humanWaitMillis(long nowMillis) {
        long waited = 0;
        for (HumanRequest request : humanRequests()) {
            long until = decision(request.id()).map(HumanDecision::decidedAtMillis).orElse(nowMillis);
            waited += Math.max(0, until - request.openedAtMillis());
        }
        return waited;
    }

    /** The note of every decision a person wrote, oldest first, for the prompt screen. */
    public List<String> decisionNotes() {
        String type = this.codec.typeOf(HumanDecision.class);
        return this.view.written(MemoryId.HUMAN_DECISIONS).stream()
                .filter(entry -> entry.type().equals(type) && entry.producer().equals(Producer.human()))
                .map(entry -> this.codec.decode(entry, HumanDecision.class).note())
                .filter(note -> !note.isBlank())
                .toList();
    }

    /** Records a request with its first links, all at once. */
    public void record(HumanRequest request, List<HumanLink> links) {
        List<NewEntry> entries = new ArrayList<>();
        entries.add(this.codec.entry(MemoryId.HUMAN_REQUESTS, request));
        links.forEach(link -> entries.add(this.codec.entry(MemoryId.HUMAN_REQUESTS, link)));
        appendAtHead(COORDINATOR, entries);
    }

    /** Records a new issue of a request's links, which makes its older links stop working. */
    public void record(List<HumanLink> links) {
        appendAtHead(COORDINATOR, links.stream().map(link -> this.codec.entry(MemoryId.HUMAN_REQUESTS, link)).toList());
    }

    private List<RecordedDecision> decisions() {
        String type = this.codec.typeOf(HumanDecision.class);
        List<RecordedDecision> decisions = new ArrayList<>();
        Set<String> decided = new HashSet<>();
        for (MemoryEntry entry : this.memory.visible(this.work, MemoryId.HUMAN_DECISIONS)) {
            if (entry.type().equals(type)) {
                HumanDecision decision = this.codec.decode(entry, HumanDecision.class);
                if (decided.add(decision.request())) {
                    decisions.add(new RecordedDecision(entry.sequence(), decision));
                }
            }
        }
        return decisions;
    }

    /** The sequence of the newest decision that sent {@code step} back, or 0. */
    private static long rerunMarker(String step, List<RecordedDecision> decisions) {
        long marker = 0;
        for (RecordedDecision recorded : decisions) {
            if (recorded.decision().step().equals(step) && reruns(recorded.decision())) {
                marker = Math.max(marker, recorded.sequence());
            }
        }
        return marker;
    }

    private static boolean reruns(HumanDecision decision) {
        return HumanOutcome.of(decision.outcome()).map(HumanOutcome::reruns).orElse(false);
    }

    private record RecordedDecision(long sequence, HumanDecision decision) {
    }

    /** Distinct steps that have at least one attempt. */
    public int stepsStarted() {
        return (int) attempts().stream().map(recorded -> recorded.attempt().step()).distinct().count();
    }

    public long tokensSpent() {
        return attempts().stream().mapToLong(recorded -> recorded.attempt().tokens()).sum();
    }

    /** Decodes the output a successful attempt stored with its record. */
    public <T> T output(RecordedAttempt recorded, Class<T> type) {
        StepAttempt attempt = recorded.attempt();
        if (!attempt.succeeded()) {
            throw new IllegalArgumentException("Attempt " + attempt.number() + " at " + attempt.step() + " failed");
        }
        MemoryEntry entry = recorded.entry();
        return this.codec.decode(new MemoryEntry(entry.work(), entry.sequence(), entry.slice(), attempt.outputType(),
                attempt.output(), entry.producer(), entry.recordedAt(), false), type);
    }

    /** The sequence of the newest visible entry of the slice, or 0. */
    public long newestSequence(MemoryId slice) {
        return this.memory.latest(this.work, slice).map(MemoryEntry::sequence).orElse(0L);
    }

    public Optional<RunState> state() {
        String type = this.codec.typeOf(RunState.class);
        List<MemoryEntry> states = this.memory.visible(this.work, MemoryId.RUN_STATUS).stream()
                .filter(entry -> entry.type().equals(type))
                .toList();
        return states.isEmpty() ? Optional.empty() : Optional.of(this.codec.decode(states.getLast(), RunState.class));
    }

    public void record(RunState state) {
        appendAtHead(COORDINATOR, List.of(this.codec.entry(MemoryId.RUN_STATUS, state)));
    }

    /**
     * Records {@code state} and the {@code job} its end calls for in one append, so the run's end is
     * never on the board without its job.
     *
     * @return the job's entry, whose sequence names the job
     */
    public MemoryEntry record(RunState state, MemoryJob job) {
        return appendAtHead(COORDINATOR, List.of(this.codec.entry(MemoryId.RUN_STATUS, state),
                this.codec.entry(MemoryId.MEMORY_JOBS, Objects.requireNonNull(job, "job")))).getLast();
    }

    /**
     * Copies {@code entries} from memory context {@code context} under {@code producer}, followed by
     * the {@link ContextLineage} that says where each came from, in one append, so no copy is on the
     * board without its lineage.
     */
    public void copyContext(Producer producer, ContextId context, List<ContextEntry> entries) {
        List<NewEntry> copies = new ArrayList<>();
        for (ContextEntry entry : entries) {
            copies.add(new NewEntry(entry.slice(), entry.type(), entry.payload()));
        }
        copies.add(this.codec.entry(MemoryId.CONTEXT_LINEAGE, ContextLineage.of(context, entries)));
        appendAtHead(producer, copies);
    }

    /** The newest governance record, if a start wrote one. */
    public Optional<RunGovernance> governance() {
        String type = this.codec.typeOf(RunGovernance.class);
        List<MemoryEntry> entries = this.memory.visible(this.work, MemoryId.GOVERNANCE).stream()
                .filter(entry -> entry.type().equals(type))
                .toList();
        return entries.isEmpty() ? Optional.empty()
                : Optional.of(this.codec.decode(entries.getLast(), RunGovernance.class));
    }

    /** A verdict code wrote without running the model, such as a checkout the git server refused. */
    public void recordDecision(AgentId agent, Object output) {
        appendAtHead(Producer.agent(Objects.requireNonNull(agent, "agent").value()),
                List.of(this.codec.entry(MemoryId.DECISIONS, Objects.requireNonNull(output, "output"))));
    }

    /** The application locator written at the first start, if the start named one. */
    public Optional<ApplicationLocator> application() {
        String type = this.codec.typeOf(ApplicationLocator.class);
        List<MemoryEntry> entries = this.memory.visible(this.work, MemoryId.APPLICATION).stream()
                .filter(entry -> entry.type().equals(type))
                .toList();
        return entries.isEmpty() ? Optional.empty()
                : Optional.of(this.codec.decode(entries.getLast(), ApplicationLocator.class));
    }

    /** Records where the technical design reads the application. Written once, at the first start. */
    public void record(ApplicationLocator locator) {
        appendAtHead(COORDINATOR, List.of(this.codec.entry(MemoryId.APPLICATION, Objects.requireNonNull(locator,
                "locator"))));
    }

    /** Records the survey the technical design is checked against. */
    public void recordSurvey(Object survey) {
        appendAtHead(COORDINATOR, List.of(this.codec.entry(MemoryId.SURVEY, Objects.requireNonNull(survey, "survey"))));
    }

    /** Records the newest facts of how the run's checkouts build and test, which the testing steps read. */
    public void recordProject(Object facts) {
        appendAtHead(COORDINATOR, List.of(this.codec.entry(MemoryId.PROJECT, Objects.requireNonNull(facts, "facts"))));
    }

    /** Records one run of a unit's tests on the factory host, or the run a person has to confirm. */
    public void recordTestRun(Object run) {
        appendAtHead(COORDINATOR, List.of(this.codec.entry(MemoryId.TEST_RUNS, Objects.requireNonNull(run, "run"))));
    }

    /** Records the technical design narrative so a later read can fetch it. */
    public void recordTechnicalDesign(String design) {
        appendAtHead(COORDINATOR, List.of(new NewEntry(MemoryId.TECHNICAL_DESIGN, "String", design)));
    }

    /** Records the asks the catalog step wrote, each line a repository and an ask id, in place of the last. */
    public void recordAsks(List<String> asks) {
        appendAtHead(COORDINATOR, List.of(new NewEntry(MemoryId.ASKS, "String", String.join("\n", asks))));
    }

    /** Records the name and version of the spec server that wrote the catalog, unless the newest entry has them. */
    public void recordSpecRelease(String release) {
        if (!this.view.latest(MemoryId.SPEC_RELEASE, String.class).filter(release::equals).isPresent()) {
            appendAtHead(COORDINATOR, List.of(new NewEntry(MemoryId.SPEC_RELEASE, "String", release)));
        }
    }

    /** Records who owns the run and the tier it started at. */
    public void record(RunGovernance governance) {
        appendAtHead(COORDINATOR, List.of(this.codec.entry(MemoryId.GOVERNANCE, Objects.requireNonNull(governance,
                "governance"))));
    }

    /** Records that a person overruled the screen on the work. */
    public void record(ScreenAllowance allowance) {
        appendAtHead(Producer.human(), List.of(this.codec.entry(MemoryId.OVERRIDES, Objects.requireNonNull(allowance,
                "allowance"))));
    }

    /** The failed attempt's record, with the manifest of its latest call's memory when it had one. */
    public void recordFailure(AttemptContext attempt, AgentId agent, StepFailure failure) {
        appendAtHead(Producer.agent(agent.value()),
                StepAttempt.failed(attempt, agent, failure).entries(this.codec, attempt.report().pack()));
    }

    /** For agents that do not write their own record; the output lands in the record alone. */
    public void recordSuccess(AttemptContext attempt, AgentId agent, Object output) {
        StepAttempt record = StepAttempt.succeeded(attempt, agent, this.codec.typeOf(output.getClass()),
                this.codec.encode(output));
        appendAtHead(Producer.agent(agent.value()), record.entries(this.codec, attempt.report().pack()));
    }

    /**
     * Puts {@code output} in place of the success the agent recorded for {@code attempt}: a record of
     * the same attempt carrying {@code output} is appended, and the agent's is hidden, so the attempt
     * and its tokens count once. With no record from the agent, the output is recorded as
     * {@link #recordSuccess} records it.
     */
    public void replaceSuccess(AttemptContext attempt, AgentId agent, Object output) {
        List<RecordedAttempt> earlier = successes(attempt);
        StepAttempt record = StepAttempt.succeeded(attempt, agent, this.codec.typeOf(output.getClass()),
                this.codec.encode(output));
        appendAtHead(Producer.agent(agent.value()),
                record.entries(this.codec, earlier.isEmpty() ? attempt.report().pack() : null));
        earlier.forEach(this::hide);
    }

    /**
     * Hides the success the agent recorded for {@code attempt}, when the factory fails the attempt
     * after the agent answered: the failure's record then stands for the attempt alone.
     */
    public void takeBackSuccess(AttemptContext attempt) {
        successes(attempt).forEach(this::hide);
    }

    private List<RecordedAttempt> successes(AttemptContext attempt) {
        return attempts(attempt.step()).stream()
                .filter(recorded -> recorded.attempt().succeeded() && recorded.attempt().number() == attempt.number())
                .toList();
    }

    private void hide(RecordedAttempt recorded) {
        atHead(() -> this.memory.hide(this.work, this.memory.head(this.work), recorded.entry().sequence()));
    }

    /** Appends at whatever the head is now, for writes that do not depend on what the board held. */
    public List<MemoryEntry> appendAtHead(Producer producer, List<NewEntry> entries) {
        return atHead(() -> this.memory.append(this.work, this.memory.head(this.work), producer, entries));
    }

    /** Makes {@code write} at the board's head, again at the new head when another writer got there first. */
    private <T> T atHead(Supplier<T> write) {
        MemoryConflictException last = null;
        for (int tries = 0; tries < APPEND_TRIES; tries++) {
            try {
                return write.get();
            }
            catch (MemoryConflictException conflict) {
                last = conflict;
            }
        }
        throw last;
    }
}
