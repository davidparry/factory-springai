package com.davidparry.factory.adapter.pass;

import java.time.Clock;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import com.embabel.agent.api.common.OperationContext;

import com.davidparry.factory.adapter.human.HumanLinks;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AskKind;
import com.davidparry.factory.domain.agent.AskRule;
import com.davidparry.factory.domain.agent.HumanOutcome;
import com.davidparry.factory.domain.agent.HumanRulebook;
import com.davidparry.factory.domain.agent.HumanRules;
import com.davidparry.factory.domain.agent.PageValues;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.HumanDecision;
import com.davidparry.factory.domain.run.HumanLink;
import com.davidparry.factory.domain.run.HumanRequest;
import com.davidparry.factory.domain.run.RequestTokens;

/**
 * Opens a request for a person when a pack's rule fires: renders its page from the step's values,
 * issues its link, writes the request and the link's hash to the run's blackboard and the link's
 * index, and holds the run at the request. A step a person has sent back {@code max-reruns} times
 * escalates instead. The link's token is kept only in memory, until the notice of the wait sends it.
 */
public final class HumanRequests {

    static final String RERUNS_EXHAUSTED = "reruns-exhausted";

    private final HumanRulebook rulebook;

    private final RequestTokens tokens;

    private final HumanLinks links;

    private final Clock clock;

    private final PassListener listener;

    private final Map<String, RequestTokens.Issued> unsent = new ConcurrentHashMap<>();

    public HumanRequests(HumanRulebook rulebook, RequestTokens tokens, HumanLinks links, Clock clock,
            PassListener listener) {
        this.rulebook = Objects.requireNonNull(rulebook, "rulebook");
        this.tokens = Objects.requireNonNull(tokens, "tokens");
        this.links = Objects.requireNonNull(links, "links");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.listener = Objects.requireNonNull(listener, "listener");
    }

    /** The rules {@code agent}'s pack sets for holding a run for a person. */
    public HumanRules rules(AgentId agent) {
        return this.rulebook.rules(agent);
    }

    /**
     * Holds the run at a new request for {@code rule} on {@code step}, which a rerun sends to
     * {@code rerun} and an approval to {@code approved}.
     *
     * @param output the output under review; empty for a failure
     * @param attempt the number of the try under review; 0 for a failure
     */
    Stage open(OperationContext context, AgentId agent, StepKey step, AskRule rule, String reason, int tries,
            String output, int attempt, Stage rerun, Stage approved) {
        HumanRules block = this.rulebook.rules(agent);
        if (reruns(context, step) >= block.maxReruns()) {
            return new Stage.Escalated(RERUNS_EXHAUSTED);
        }
        WorkId work = new WorkId(context.getAgentProcess().getId());
        RequestTokens.Issued issued = this.tokens.issue();
        long now = this.clock.millis();
        String html = rule.page().template().render(new PageValues(work.value(), agent.value(), step.value(),
                reason, tries, output));
        HumanRequest request = new HumanRequest(issued.request(), agent.value(), step.value(), rule.kind().code(),
                rule.when().code(), rule.position(), reason, tries, attempt, title(rule.kind(), agent), html,
                rule.page().schema(), rule.page().ui(), rule.page().outcomes().stream().map(HumanOutcome::code).toList(),
                block.inboxesFor(rule), now, now + block.expires().toMillis());
        this.links.create(issued.hash(), work, request.id());
        context.addObject(request);
        context.addObject(new HumanLink(request.id(), issued.hash(), now));
        this.unsent.put(request.id(), issued);
        this.listener.humanRequested(agent, request.kind(), request.rule());
        return new Stage.AwaitingPerson(request.id(), rerun, approved);
    }

    /** The link this node issued for {@code request} and has not sent yet, once. */
    public Optional<RequestTokens.Issued> unsent(String request) {
        return Optional.ofNullable(this.unsent.remove(request));
    }

    /** How many times a person sent {@code step} back to run again. */
    static int reruns(OperationContext context, StepKey step) {
        return (int) context.objectsOfType(HumanDecision.class).stream()
                .filter(decision -> decision.step().equals(step.value()))
                .filter(decision -> HumanOutcome.of(decision.outcome()).filter(HumanOutcome::reruns).isPresent())
                .count();
    }

    static String title(AskKind kind, AgentId agent) {
        return kind == AskKind.REVIEW ? "Review the " + agent.value() + " output"
                : "Decide how " + agent.value() + " goes on";
    }
}
