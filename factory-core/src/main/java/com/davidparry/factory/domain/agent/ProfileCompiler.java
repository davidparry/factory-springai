package com.davidparry.factory.domain.agent;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Settles the factory's default rules and the overlays laid on them into one
 * {@link CompiledProfile}. An overlay adds rules and replaces a default or a preference with its
 * own. It may restate a hard constraint or a required procedure only as strongly: the same kind or
 * a stronger one, for at least the same agents, naming at least the same checks. Every rule that
 * conflicts, a rule written twice in one file included, is named in one failure, so startup stops
 * on all of them at once. Nothing is read here; the compiler is given the sources.
 */
public final class ProfileCompiler {

    /** {@code defaults} with each of {@code overlays} laid on it, in order. */
    public CompiledProfile compile(ProfileSource defaults, List<ProfileSource> overlays) {
        Objects.requireNonNull(defaults, "defaults");
        Objects.requireNonNull(overlays, "overlays");
        List<String> conflicts = new ArrayList<>();
        Map<String, Placed> rules = new LinkedHashMap<>();
        for (ProfileRule rule : once(defaults, conflicts)) {
            rules.put(rule.id(), new Placed(rule, defaults.name()));
        }
        for (ProfileSource overlay : overlays) {
            for (ProfileRule rule : once(overlay, conflicts)) {
                Placed laid = rules.get(rule.id());
                if (laid != null && weakens(rule, laid.rule())) {
                    conflicts.add("rule '%s' in %s weakens the %s in %s".formatted(rule.id(), overlay.name(),
                            laid.rule().kind().name().toLowerCase(Locale.ROOT).replace('_', ' '), laid.source()));
                }
                rules.put(rule.id(), new Placed(rule, overlay.name()));
            }
        }
        if (!conflicts.isEmpty()) {
            throw new IllegalStateException("The profile has rules that conflict: " + String.join("; ", conflicts));
        }
        return new CompiledProfile(rules.values().stream().map(Placed::rule).toList());
    }

    /** The rules of {@code source}, each id once; a repeated id is a conflict. */
    private static List<ProfileRule> once(ProfileSource source, List<String> conflicts) {
        Set<String> seen = new HashSet<>();
        List<ProfileRule> rules = new ArrayList<>();
        for (ProfileRule rule : source.rules()) {
            if (seen.add(rule.id())) {
                rules.add(rule);
            }
            else {
                conflicts.add("rule '%s' is written twice in %s".formatted(rule.id(), source.name()));
            }
        }
        return rules;
    }

    /** Whether {@code replacement} binds less than {@code laid}, which only a must-rule forbids. */
    private static boolean weakens(ProfileRule replacement, ProfileRule laid) {
        if (!laid.kind().atLeast(RuleKind.REQUIRED_PROCEDURE)) {
            return false;
        }
        return !replacement.kind().atLeast(laid.kind()) || !replacement.coversAgentsOf(laid)
                || !replacement.checks().containsAll(laid.checks());
    }

    private record Placed(ProfileRule rule, String source) {
    }
}
