package com.davidparry.factory.domain.run;

import java.time.Clock;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AskCondition;
import com.davidparry.factory.domain.agent.AskKind;
import com.davidparry.factory.domain.agent.AskRule;
import com.davidparry.factory.domain.agent.HumanOutcome;
import com.davidparry.factory.domain.agent.HumanRulebook;
import com.davidparry.factory.domain.agent.HumanRules;
import com.davidparry.factory.domain.agent.PageValues;
import com.davidparry.factory.domain.agent.StepAttempt;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.agent.StepOptions;
import com.davidparry.factory.domain.memory.WorkId;

/**
 * Asks a person when a rule in an agent's pack says so, and holds the run at the request until they
 * decide. The run's {@link RunDriver} checks it before every step and wherever a step would otherwise
 * end the run; the rules themselves come from each pack's {@code human} block, in pack order.
 *
 * <ul>
 * <li>An open request holds the run {@code waiting}; once it expires, the next pass escalates the run
 * with {@code decision-expired}.</li>
 * <li>{@code reject} ends the run failed with {@code rejected-by-person}. {@code approve} lets the
 * output stand. {@code proceed} and {@code needs-info} send the step back: the {@link RunBoard}
 * leaves out its earlier attempts, and a {@code needs-info} note becomes its retry note.</li>
 * <li>The newest success on the board is reviewed when a review rule holds for it and no request
 * names it yet, so a crash between the success and the request does not skip the review.</li>
 * <li>A rule that fires on a step a person has already sent back {@code max-reruns} times escalates
 * the run with {@code reruns-exhausted} instead of asking again.</li>
 * </ul>
 *
 * <p>The link's token is issued here, kept in the request's {@link Stop}, and never stored: the
 * board keeps its hash, in the request's {@link HumanLink} and in the name of the link's index work.
 */
public final class HumanGate {

    private final HumanRulebook rules;

    private final RequestTokens tokens;

    private final HumanLinks links;

    private final HumanNotifier notifier;

    private final Clock clock;

    private final String linkBase;

    /**
     * @param linkBase the address of the request page; a link is this, {@code #}, and the token
     */
    public HumanGate(HumanRulebook rules, RequestTokens tokens, HumanLinks links, HumanNotifier notifier, Clock clock,
            String linkBase) {
        this.rules = Objects.requireNonNull(rules, "rules");
        this.tokens = Objects.requireNonNull(tokens, "tokens");
        this.links = Objects.requireNonNull(links, "links");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.linkBase = Objects.requireNonNull(linkBase, "linkBase");
    }

    private HumanGate(Clock clock) {
        this.rules = HumanRulebook.none();
        this.tokens = null;
        this.links = null;
        this.notifier = HumanNotifier.none();
        this.clock = clock;
        this.linkBase = "";
    }

    /** Whether {@code agent}'s pack asks a person when the step fails, so the model need not run. */
    public boolean asksOnFailure(AgentId agent) {
        return this.rules.rules(agent).failed().isPresent();
    }

    /**
     * A gate with no rules: it never asks, though it still holds a run at a request another process
     * opened.
     */
    public static HumanGate none(Clock clock) {
        return new HumanGate(Objects.requireNonNull(clock, "clock"));
    }

    /**
     * Where the run stands with people before its next step: held at an open request, ended by a
     * rejection or an expiry, or held at a review the newest success is owed. Empty lets the step run.
     */
    public Optional<Stop> check(RunBoard board) {
        List<HumanRequest> requests = board.humanRequests();
        if (!requests.isEmpty()) {
            HumanRequest newest = requests.getLast();
            Optional<HumanDecision> decision = board.decision(newest.id());
            if (decision.isEmpty()) {
                if (this.clock.millis() >= newest.expiresAtMillis()) {
                    return Optional.of(Stop.of(RunStatus.ESCALATED, "decision-expired", newest.step()));
                }
                return Optional.of(new Stop(RunStatus.WAITING, newest.waitingReason(), newest.step(), newest, null));
            }
            if (HumanOutcome.REJECT.code().equals(decision.get().outcome())) {
                return Optional.of(Stop.of(RunStatus.FAILED, "rejected-by-person", newest.step()));
            }
        }
        return owedReview(board, requests);
    }

    /** The step's try limits, and the note of the person who last sent it back with {@code needs-info}. */
    public StepOptions options(RunBoard board, AgentId agent, StepKey step) {
        String note = board.lastRerun(step)
                .filter(decision -> HumanOutcome.NEEDS_INFO.code().equals(decision.outcome()))
                .map(HumanDecision::note)
                .orElse(null);
        return new StepOptions(this.rules.rules(agent).tryLimits(), note);
    }

    /**
     * The step would end the run, failed or escalated, for {@code reason}: its pack's {@code failed}
     * rule asks a person instead. Empty when the pack has none.
     */
    public Optional<Stop> failed(RunBoard board, AgentId agent, StepKey step, String reason) {
        return this.rules.rules(agent).failed().map(rule -> open(board, agent, step, rule, reason,
                board.history(step).consecutiveFailures(), "", 0));
    }

    /** The step reached the try limit of the {@code tries} rule at {@code position}. */
    public Stop paused(RunBoard board, AgentId agent, StepKey step, int position, String reason) {
        return open(board, agent, step, this.rules.rules(agent).rule(position), reason,
                board.history(step).consecutiveFailures(), "", 0);
    }

    /**
     * Readiness ran out of clarification rounds: its {@code failed} rule asks a person about its newest
     * round. Empty when the pack has none.
     */
    public Optional<Stop> roundsExhausted(RunBoard board) {
        return board.newestSuccess()
                .filter(recorded -> recorded.attempt().agent().equals(AgentId.READINESS.value()))
                .flatMap(recorded -> failed(board, AgentId.READINESS, new StepKey(recorded.attempt().step()),
                        "clarification-rounds"));
    }

    /** Time the run has spent waiting for people's decisions, which its deadline leaves out. */
    public long waitedMillis(RunBoard board) {
        return board.humanWaitMillis(this.clock.millis());
    }

    /**
     * What the run's status notice says of the request it stops at. The link is there only when this
     * pass opened the request and its inboxes include the status topic.
     */
    public StatusNotice.Request statusRequest(Stop stop) {
        HumanRequest request = stop.request();
        if (request == null) {
            return null;
        }
        String link = stop.opened() && this.notifier.onStatusTopic(request.inboxes()) ? link(stop.issued()) : null;
        return new StatusNotice.Request(request.id(), request.kind(), request.step(), request.expiresAtMillis(), link);
    }

    /** Sends the link of the request this pass opened to the inboxes its rule names. */
    public void notifyOpened(WorkId work, Stop stop) {
        if (!stop.opened()) {
            return;
        }
        HumanRequest request = stop.request();
        this.notifier.opened(new HumanNotice(work, request.id(), request.kind(), request.agent(), request.step(),
                request.rule(), request.title(), request.expiresAtMillis(), HumanLinks.work(stop.issued().hash()),
                link(stop.issued()), "", request.inboxes()));
    }

    private Optional<Stop> owedReview(RunBoard board, List<HumanRequest> requests) {
        Optional<RecordedAttempt> success = board.newestSuccess();
        if (success.isEmpty()) {
            return Optional.empty();
        }
        StepAttempt attempt = success.get().attempt();
        AgentId agent = new AgentId(attempt.agent());
        HumanRules block = this.rules.rules(agent);
        long sequence = success.get().entry().sequence();
        if (block.review().isEmpty() || requests.stream().anyMatch(request -> request.attempt() == sequence)) {
            return Optional.empty();
        }
        for (AskRule rule : block.review()) {
            if (holds(rule, attempt)) {
                return Optional.of(open(board, agent, new StepKey(attempt.step()), rule, "", 0, attempt.output(),
                        sequence));
            }
        }
        return Optional.empty();
    }

    /** A review rule is {@code always}, which holds for every success, or {@code output}. */
    private static boolean holds(AskRule rule, StepAttempt attempt) {
        return !(rule.when() instanceof AskCondition.Output output) || output.check().matches(attempt.output());
    }

    private Stop open(RunBoard board, AgentId agent, StepKey step, AskRule rule, String reason, int tries,
            String output, long attempt) {
        HumanRules block = this.rules.rules(agent);
        if (board.reruns(step) >= block.maxReruns()) {
            return Stop.of(RunStatus.ESCALATED, "reruns-exhausted", step.value());
        }
        RequestTokens.Issued issued = this.tokens.issue();
        long now = this.clock.millis();
        String html = rule.page().template().render(new PageValues(board.work().value(), agent.value(), step.value(),
                reason, tries, output));
        HumanRequest request = new HumanRequest(issued.request(), agent.value(), step.value(), rule.kind().code(),
                rule.when().code(), rule.position(), reason, tries, attempt, title(rule.kind(), agent), html,
                rule.page().schema(), rule.page().ui(), rule.page().outcomes().stream().map(HumanOutcome::code).toList(),
                block.inboxesFor(rule), now, now + block.expires().toMillis());
        this.links.create(issued.hash(), board.work(), request.id());
        board.record(request, new HumanLink(request.id(), issued.hash(), now));
        return new Stop(RunStatus.WAITING, rule.kind().waitingReason(), step.value(), request, issued);
    }

    private String link(RequestTokens.Issued issued) {
        return this.linkBase + "#" + issued.token();
    }

    private static String title(AskKind kind, AgentId agent) {
        return kind == AskKind.REVIEW ? "Review the " + agent.value() + " output"
                : "Decide how " + agent.value() + " goes on";
    }

    /**
     * Where a pass stops because of a person's request.
     *
     * @param request the request the run waits at, or {@code null} when it ends
     * @param issued the link of a request this pass opened, or {@code null}
     */
    public record Stop(RunStatus status, String reason, String step, HumanRequest request,
            RequestTokens.Issued issued) {

        public Stop {
            Objects.requireNonNull(status, "status");
            Objects.requireNonNull(reason, "reason");
        }

        static Stop of(RunStatus status, String reason, String step) {
            return new Stop(status, reason, step, null, null);
        }

        /** Whether this pass opened the request, so its link goes out. */
        public boolean opened() {
            return this.issued != null;
        }
    }
}
