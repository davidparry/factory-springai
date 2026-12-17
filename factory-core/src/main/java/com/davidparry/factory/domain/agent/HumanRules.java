package com.davidparry.factory.domain.agent;

import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * A pack's {@code human} block: the rules that ask a person, in the order they are checked, who
 * hears about a request, how long it stays open, and how often a person may send one step back.
 * A pack without the block has no rules and never asks.
 *
 * @param inboxes the inbox names a rule without its own list tells; empty for the environment's
 *        default inboxes
 * @param expires how long a request stays open before the run escalates with {@code decision-expired}
 * @param maxReruns reruns of one step a person may ask for; a rule that fires again after them
 *        escalates the run with {@code reruns-exhausted}
 */
public record HumanRules(List<AskRule> ask, List<String> inboxes, Duration expires, int maxReruns) {

    /** The check a pack with at least one rule has bound, by the id a rule names it with. */
    public static final CheckId CHECK = new CheckId("human-rules");

    public static final Duration DEFAULT_EXPIRES = Duration.ofHours(72);

    public static final int DEFAULT_MAX_RERUNS = 2;

    public HumanRules {
        ask = ask == null ? List.of() : List.copyOf(ask);
        inboxes = inboxes == null ? List.of() : List.copyOf(inboxes);
        expires = expires == null ? DEFAULT_EXPIRES : expires;
        if (expires.isNegative() || expires.isZero()) {
            throw new IllegalArgumentException("A request needs a positive expiry");
        }
        if (maxReruns < 0) {
            throw new IllegalArgumentException("max-reruns cannot be negative");
        }
        for (int i = 0; i < ask.size(); i++) {
            if (ask.get(i).position() != i + 1) {
                throw new IllegalArgumentException("Rule " + (i + 1) + " is numbered " + ask.get(i).position());
            }
        }
    }

    /** No rules: the agent never asks. */
    public static HumanRules none() {
        return new HumanRules(List.of(), List.of(), DEFAULT_EXPIRES, DEFAULT_MAX_RERUNS);
    }

    public boolean isEmpty() {
        return this.ask.isEmpty();
    }

    /** The rules checked after a successful try, in pack order. */
    public List<AskRule> review() {
        return this.ask.stream()
                .filter(rule -> rule.kind() == AskKind.REVIEW && !(rule.when() instanceof AskCondition.Confirm))
                .toList();
    }

    /** The {@code confirm} rule, which asks before design, if the pack has one. */
    public Optional<AskRule> confirm() {
        return this.ask.stream().filter(rule -> rule.when() instanceof AskCondition.Confirm).findFirst();
    }

    /** The {@code failed} rule, if the pack has one. */
    public Optional<AskRule> failed() {
        return this.ask.stream().filter(rule -> rule.when() instanceof AskCondition.Failed).findFirst();
    }

    /** Each {@code tries} rule as the step's own try limit, in pack order. */
    public List<TryLimit> tryLimits() {
        return this.ask.stream()
                .filter(rule -> rule.when() instanceof AskCondition.Tries)
                .map(rule -> {
                    AskCondition.Tries tries = (AskCondition.Tries) rule.when();
                    return new TryLimit(rule.position(), tries.tries(), tries.kinds());
                })
                .toList();
    }

    /** The rule at {@code position}, from 1. */
    public AskRule rule(int position) {
        if (position < 1 || position > this.ask.size()) {
            throw new IllegalArgumentException("There is no rule " + position);
        }
        return this.ask.get(position - 1);
    }

    /** The inbox names {@code rule} tells: its own list, else the pack's. */
    public List<String> inboxesFor(AskRule rule) {
        Objects.requireNonNull(rule, "rule");
        return rule.inboxes().isEmpty() ? this.inboxes : rule.inboxes();
    }
}
