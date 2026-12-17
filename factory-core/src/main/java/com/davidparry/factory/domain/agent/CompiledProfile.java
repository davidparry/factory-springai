package com.davidparry.factory.domain.agent;

import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;

import com.davidparry.factory.domain.memory.TextDigest;

/**
 * The rules a {@link ProfileCompiler} settled on, strongest kind first and by id within a kind, so
 * the same rules give the same instructions and the same revision wherever they were written.
 * The revision is the SHA-256 of the rules' canonical form.
 */
public final class CompiledProfile {

    private static final Comparator<ProfileRule> ORDER = Comparator.comparing(ProfileRule::kind)
            .thenComparing(ProfileRule::id);

    private final List<ProfileRule> rules;

    private final String revision;

    CompiledProfile(List<ProfileRule> rules) {
        this.rules = Objects.requireNonNull(rules, "rules").stream().sorted(ORDER).toList();
        this.revision = TextDigest.sha256(canonical(this.rules));
    }

    /** A profile without rules: every agent's prompt and checks are its pack's alone. */
    public static CompiledProfile empty() {
        return new CompiledProfile(List.of());
    }

    public List<ProfileRule> rules() {
        return this.rules;
    }

    public String revision() {
        return this.revision;
    }

    /**
     * What {@code agent}'s system prompt ends with: each rule for it that is sent to a model, under
     * a {@code ## Profile} heading; empty when there is none, so the prompt is its pack's alone.
     */
    public String instructionsFor(AgentId agent) {
        List<ProfileRule> sent = this.rules.stream()
                .filter(rule -> rule.kind().rendered() && rule.appliesTo(agent))
                .toList();
        if (sent.isEmpty()) {
            return "";
        }
        StringBuilder text = new StringBuilder("## Profile");
        for (ProfileRule rule : sent) {
            text.append("\n- ").append(rule.kind().label()).append(": ").append(rule.text());
        }
        return text.toString();
    }

    /** The checks the rules for {@code agent} name, by id. */
    public Set<CheckId> checksFor(AgentId agent) {
        Set<CheckId> checks = new TreeSet<>(Comparator.comparing(CheckId::value));
        this.rules.stream().filter(rule -> rule.appliesTo(agent)).forEach(rule -> checks.addAll(rule.checks()));
        return checks;
    }

    /** Fails, naming each rule, when a rule is for an agent {@code known} does not hold. */
    public void requireKnownAgents(Collection<AgentId> known) {
        Set<String> unknown = new LinkedHashSet<>();
        for (ProfileRule rule : this.rules) {
            rule.agents().stream().filter(agent -> !known.contains(agent))
                    .forEach(agent -> unknown.add("rule '%s' names agent '%s'".formatted(rule.id(), agent)));
        }
        if (!unknown.isEmpty()) {
            throw new IllegalStateException("The profile is for agents no pack defines: " + String.join("; ", unknown));
        }
    }

    /** Each field with its length first, so no text can move a boundary between two fields. */
    private static String canonical(List<ProfileRule> rules) {
        StringBuilder canonical = new StringBuilder();
        for (ProfileRule rule : rules) {
            field(canonical, rule.id());
            field(canonical, rule.kind().name());
            field(canonical, String.join(",", rule.agents().stream().map(AgentId::value).sorted().toList()));
            field(canonical, String.join(",", rule.checks().stream().map(CheckId::value).sorted().toList()));
            field(canonical, rule.text());
            canonical.append('\n');
        }
        return canonical.toString();
    }

    private static void field(StringBuilder canonical, String value) {
        canonical.append(value.length()).append(':').append(value).append(';');
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof CompiledProfile compiled && this.revision.equals(compiled.revision);
    }

    @Override
    public int hashCode() {
        return this.revision.hashCode();
    }

    @Override
    public String toString() {
        return "CompiledProfile[rules=" + this.rules.size() + ", revision=" + this.revision + "]";
    }
}
