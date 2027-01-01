package com.davidparry.factory.domain.run;

import java.time.Clock;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AskCondition;
import com.davidparry.factory.domain.agent.AskKind;
import com.davidparry.factory.domain.agent.AskRule;
import com.davidparry.factory.domain.agent.HumanOutcome;
import com.davidparry.factory.domain.agent.HumanPage;
import com.davidparry.factory.domain.agent.HumanRulebook;
import com.davidparry.factory.domain.agent.HumanRules;
import com.davidparry.factory.domain.agent.PageValues;
import com.davidparry.factory.domain.agent.StepAttempt;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.agent.StepOptions;
import com.davidparry.factory.domain.memory.WorkId;

/**
 * Asks a person when a rule in an agent's pack says so, and holds the run at the request until they
 * decide. The run's {@link RunDriver} asks it where the run stands before it routes to the next node,
 * and wherever a step would otherwise end the run; the rules themselves come from each pack's
 * {@code human} block, in pack order.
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
 * <li>Requirements the catalog step wrote wait before design for a person's decision on the
 * catalog pack's {@code confirm} rule: {@code approve} confirms them, and {@code needs-info} sends
 * the catalog step back. An ask a later step leaves not confirmed or not ready asks again, since
 * the approval before it was of what its page showed.</li>
 * </ul>
 *
 * <p>Each inbox the request goes to is issued a link of its own here. The tokens are kept in the
 * request's {@link Stop} and never stored: the board keeps each hash, in the request's
 * {@link HumanLink} and in the name of the link's index work. Whoever holds a link decides, and the
 * decision records the inbox the link was sent to, not the person who used it.
 */
public final class HumanGate {

    /** Why a run whose catalog no person may confirm stops before design. */
    static final String UNCONFIRMED = "unconfirmed-catalog";

    private static final AskRule PROPOSAL_RULE = new AskRule(1, new AskCondition.Always(),
            new HumanPage(
                    "A critical security proposal waits for a person before later requirements proceed.\n\n{{reason}}",
                    values -> "<p>A critical security proposal waits for a person before later requirements proceed.</p>"
                            + "<p>" + values.reason() + "</p>",
                    AskKind.REVIEW.outcomes(), "{\"type\":\"object\"}", "{}"),
            List.of());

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
     * Where the run stands with people, read from its board without writing to it: waiting at its
     * newest request while nobody has decided it, ended once that request expired or a person
     * rejected it, and waiting, with no request yet, at the review the newest success is owed, which
     * {@link #review} opens. Empty lets the run go where its board routes.
     */
    public Optional<Stop> hold(RunBoard board) {
        List<HumanRequest> requests = board.humanRequests();
        if (!requests.isEmpty()) {
            HumanRequest newest = requests.getLast();
            Optional<HumanDecision> decision = board.decision(newest.id());
            if (decision.isEmpty()) {
                return Optional.of(expired(newest) ? Stop.of(RunStatus.ESCALATED, "decision-expired", newest.step())
                        : waitingAt(newest));
            }
            if (HumanOutcome.REJECT.code().equals(decision.get().outcome())) {
                return Optional.of(Stop.of(RunStatus.FAILED, "rejected-by-person", newest.step()));
            }
        }
        return owed(board, requests)
                .map(owed -> Stop.of(RunStatus.WAITING, owed.rule().kind().waitingReason(), owed.step().value()));
    }

    /**
     * Opens the review {@link #hold} found the newest success owed and holds the run at it, or ends
     * the run once a person has sent the step back {@code max-reruns} times.
     */
    public Stop review(RunBoard board) {
        Owed owed = owed(board, board.humanRequests()).orElseThrow();
        return open(board, owed.agent(), owed.step(), owed.rule(), "", 0, owed.output(), owed.sequence());
    }

    /** Holds the run at {@code request}, which an earlier pass opened, so none of its links go out again. */
    public Stop waitingAt(HumanRequest request) {
        return new Stop(RunStatus.WAITING, request.waitingReason(), request.step(), request, Map.of());
    }

    /** Whether nobody can decide {@code request} any more, because its time ran out. */
    public boolean expired(HumanRequest request) {
        return this.clock.millis() >= request.expiresAtMillis();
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
     * Design waits for a person to confirm the requirements the catalog step wrote: the pack's
     * {@code confirm} rule asks about the catalog's success at {@code attempt}, and its page shows
     * {@code reason}. Without the rule the run escalates with {@code unconfirmed-catalog}, because
     * design does not start from requirements no person confirmed.
     */
    public Stop confirm(RunBoard board, AgentId agent, StepKey step, String reason, long attempt) {
        return this.rules.rules(agent).confirm().map(rule -> open(board, agent, step, rule, reason, 0, "", attempt))
                .orElseGet(() -> Stop.of(RunStatus.ESCALATED, UNCONFIRMED, step.value()));
    }

    /**
     * A critical security proposal waits for a person when auto-approve is off. The request names
     * the checkpoint's success at {@code attempt}. A gate with no tokens escalates with
     * {@code security-proposal}.
     */
    public Stop proposal(RunBoard board, AgentId agent, StepKey step, String reason, long attempt) {
        if (this.tokens == null) {
            return Stop.of(RunStatus.ESCALATED, "security-proposal", step.value());
        }
        return open(board, agent, step, PROPOSAL_RULE, reason, 0, "", attempt);
    }

    /**
     * Whether a person approved the newest {@code confirm} request about the success at
     * {@code attempt}, and no step has run since. The approval is of the catalog its page showed:
     * once the run has gone on from it, it does not cover what a later step writes under the asks.
     */
    public boolean approved(RunBoard board, long attempt) {
        String confirm = new AskCondition.Confirm().code();
        return board.humanRequests().stream()
                .filter(request -> confirm.equals(request.rule()) && request.attempt() == attempt)
                .reduce((older, newer) -> newer)
                .filter(request -> !board.attemptedSince(request.id()))
                .flatMap(request -> board.decision(request.id()))
                .filter(decision -> HumanOutcome.APPROVE.code().equals(decision.outcome()))
                .isPresent();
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
     * pass opened the request and one of its inboxes is the status topic, whose own link it is.
     */
    public StatusNotice.Request statusRequest(Stop stop) {
        HumanRequest request = stop.request();
        if (request == null) {
            return null;
        }
        String link = stop.issued().entrySet().stream()
                .filter(issued -> this.notifier.onStatusTopic(inboxes(request, issued.getKey())))
                .findFirst().map(issued -> link(issued.getValue())).orElse(null);
        return new StatusNotice.Request(request.id(), request.kind(), request.step(), request.expiresAtMillis(), link);
    }

    /** Sends each inbox the request this pass opened goes to the link issued to it. */
    public void notifyOpened(WorkId work, Stop stop) {
        HumanRequest request = stop.request();
        stop.issued().forEach((inbox, issued) -> this.notifier.opened(new HumanNotice(work, request.id(),
                request.kind(), request.agent(), request.step(), request.rule(), request.title(),
                request.expiresAtMillis(), HumanLinks.work(issued.hash()), link(issued), "", inboxes(request, inbox))));
    }

    /** Where the link issued to {@code inbox} goes: that inbox, or the request's inboxes for the unnamed link. */
    static List<String> inboxes(HumanRequest request, String inbox) {
        return inbox.isEmpty() ? request.inboxes() : List.of(inbox);
    }

    /** The inboxes links are issued to: {@code recipients}, or one unnamed link when there are none. */
    static List<String> named(List<String> recipients) {
        return recipients.isEmpty() ? List.of("") : recipients;
    }

    /** The review the newest success is owed: a review rule holds for it, and no request names it yet. */
    private Optional<Owed> owed(RunBoard board, List<HumanRequest> requests) {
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
                return Optional.of(new Owed(agent, new StepKey(attempt.step()), rule, attempt.output(), sequence));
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
        List<String> inboxes = block.inboxesFor(rule);
        RequestTokens.Issued first = this.tokens.issue();
        Map<String, RequestTokens.Issued> issued = new LinkedHashMap<>();
        for (String inbox : named(this.notifier.recipients(inboxes))) {
            issued.put(inbox, issued.isEmpty() ? first : this.tokens.reissue(first.request()));
        }
        long now = this.clock.millis();
        String html = rule.page().template().render(new PageValues(board.work().value(), agent.value(), step.value(),
                reason, tries, output));
        HumanRequest request = new HumanRequest(first.request(), agent.value(), step.value(), rule.kind().code(),
                rule.when().code(), rule.position(), reason, tries, attempt, title(rule, agent), html,
                rule.page().schema(), rule.page().ui(), rule.page().outcomes().stream().map(HumanOutcome::code).toList(),
                inboxes, now, now + block.expires().toMillis());
        List<HumanLink> links = new ArrayList<>();
        issued.forEach((inbox, link) -> {
            this.links.create(link.hash(), board.work(), request.id(), HumanLink.issuedTo(inbox));
            links.add(new HumanLink(request.id(), link.hash(), now, HumanLink.issuedTo(inbox), 1));
        });
        board.record(request, links);
        return new Stop(RunStatus.WAITING, rule.kind().waitingReason(), step.value(), request, issued);
    }

    private String link(RequestTokens.Issued issued) {
        return this.linkBase + "#" + issued.token();
    }

    private static String title(AskRule rule, AgentId agent) {
        if (rule.when() instanceof AskCondition.Confirm) {
            return "Confirm the " + agent.value() + " requirements before design";
        }
        return rule.kind() == AskKind.REVIEW ? "Review the " + agent.value() + " output"
                : "Decide how " + agent.value() + " goes on";
    }

    /** A review a success is owed: the step's agent, the step, the rule that asks, its output and its sequence. */
    private record Owed(AgentId agent, StepKey step, AskRule rule, String output, long sequence) {
    }

    /**
     * Where a pass stops because of a person's request.
     *
     * @param request the request the run waits at, or {@code null} when it ends
     * @param issued the links of a request this pass opened, by the inbox each was issued to, in the
     *        order they go out; the empty name stands for a link issued to no inbox of its own. Empty
     *        when this pass opened no request.
     */
    public record Stop(RunStatus status, String reason, String step, HumanRequest request,
            Map<String, RequestTokens.Issued> issued) {

        public Stop {
            Objects.requireNonNull(status, "status");
            Objects.requireNonNull(reason, "reason");
            issued = issued == null ? Map.of() : Collections.unmodifiableMap(new LinkedHashMap<>(issued));
        }

        static Stop of(RunStatus status, String reason, String step) {
            return new Stop(status, reason, step, null, Map.of());
        }

        /** Whether this pass opened the request, so its links go out. */
        public boolean opened() {
            return !this.issued.isEmpty();
        }
    }
}
