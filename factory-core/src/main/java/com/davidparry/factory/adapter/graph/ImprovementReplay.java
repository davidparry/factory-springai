package com.davidparry.factory.adapter.graph;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.jspecify.annotations.Nullable;

import com.davidparry.factory.adapter.improvement.Replay;
import com.davidparry.factory.domain.improvement.ReplayTurn;
import com.davidparry.factory.domain.improvement.TurnKind;
import com.davidparry.factory.domain.model.TokenEstimator;
import com.davidparry.factory.domain.run.RunStatus;

/** An evidence view for model calls only. None of its compaction changes the audit rows. */
record ImprovementReplay(List<Evidence> evidence, String fallback) {

    private static final String REPLY = "\nreply:\n";

    private static final String CAPPED = "\ncapped:\n";

    private static final String CLIPPED = "\n[excerpt]\n";

    private static final Set<String> MESSAGE_ROLES = Set.of("SYSTEM", "USER", "ASSISTANT", "TOOL");

    static ImprovementReplay of(List<ReplayTurn> turns, @Nullable String snapshot, @Nullable RunStatus status) {
        String metrics = snapshot;
        if (metrics == null || metrics.isBlank()) {
            metrics = turns.stream().filter(turn -> turn.kind() == TurnKind.METRICS).reduce((a, b) -> b)
                    .map(ReplayTurn::payload).orElse("");
        }
        String fallback = fallback(turns, metrics, status);
        Map<String, Evidence> distinct = new LinkedHashMap<>();
        Set<String> screens = new HashSet<>();
        turns.stream().filter(turn -> turn.kind() == TurnKind.SCREEN).forEach(turn -> {
            String screen = screenKey(turn.payload());
            screens.add(screen);
            screens.add(turn.payload().strip());
            add(distinct, turn, "SCREEN", screen, 2);
        });
        for (ReplayTurn turn : turns) {
            if (Replay.improvementAgent(turn.agent())) {
                continue;
            }
            String payload = turn.payload();
            switch (turn.kind()) {
                case MODEL -> {
                    int reply = payload.indexOf(REPLY);
                    if (payload.startsWith("prompt:\n") && reply >= 0) {
                        add(distinct, turn, "MODEL reply", payload.substring(reply + REPLY.length()), 1);
                        addPrompt(distinct, screens, turn, payload.substring("prompt:\n".length(), reply));
                    }
                    else {
                        // Older or imported rows may contain only the reply.
                        add(distinct, turn, "MODEL reply",
                                payload.startsWith("reply:\n") ? payload.substring("reply:\n".length()) : payload, 1);
                    }
                }
                case TOOL -> {
                    int capped = payload.lastIndexOf(CAPPED);
                    if (capped >= 0) {
                        add(distinct, turn, "TOOL capped", payload.substring(capped + CAPPED.length()), 2);
                    }
                }
                case PACK, CONTEXT -> add(distinct, turn, turn.kind().name(), payload, 3);
                case SCREEN, METRICS, JUDGMENT -> {
                }
            }
        }
        List<Evidence> evidence = new ArrayList<>(distinct.values());
        if (!metrics.isBlank()) {
            evidence.add(new Evidence(Long.MAX_VALUE, null, "METRICS\n", metrics.strip(), 0));
        }
        return new ImprovementReplay(List.copyOf(evidence), fallback);
    }

    private static void addPrompt(Map<String, Evidence> distinct, Set<String> screens, ReplayTurn turn, String prompt) {
        boolean tool = false;
        for (String paragraph : prompt.split("\\R\\s*\\R")) {
            int newline = paragraph.indexOf('\n');
            String role = newline < 0 ? paragraph.strip() : paragraph.substring(0, newline).strip();
            if (MESSAGE_ROLES.contains(role)) {
                tool = "TOOL".equals(role);
                paragraph = newline < 0 ? "" : paragraph.substring(newline + 1);
            }
            if (!tool && !screens.contains(paragraph.strip())) {
                add(distinct, turn, "MODEL prompt excerpt", paragraph, 4);
            }
        }
    }

    private static void add(Map<String, Evidence> distinct, ReplayTurn turn, String label, String raw, int priority) {
        String text = raw.strip();
        if (text.isEmpty()) {
            return;
        }
        String agent = turn.agent();
        String header = label + " agent=" + agent + " attempt=" + turn.attempt() + " model=" + turn.model() + '\n';
        Evidence evidence = new Evidence(turn.sequence(), agent, header, text, priority);
        String scope = "SCREEN".equals(label) || "MODEL prompt excerpt".equals(label) ? "" : agent;
        String key = label + '\0' + scope + '\0' + text;
        distinct.put(key, evidence);
    }

    private static String screenKey(String payload) {
        return payload.startsWith("cached: ") && payload.indexOf('\n') >= 0
                ? payload.substring(payload.indexOf('\n') + 1) : payload;
    }

    private static String fallback(List<ReplayTurn> turns, String metrics, @Nullable RunStatus status) {
        List<ReplayTurn> agents = turns.stream().filter(turn -> turn.agent() != null && !turn.agent().isBlank()
                && !Replay.improvementAgent(turn.agent()) && turn.kind() != TurnKind.JUDGMENT
                && turn.kind() != TurnKind.METRICS && turn.kind() != TurnKind.SCREEN).toList();
        if (status != null && status.isFinal() && status != RunStatus.COMPLETED) {
            for (String line : metrics.split("\n")) {
                if (line.matches("step: [a-z][a-z0-9.-]*")) {
                    String step = line.substring("step: ".length());
                    if (!Replay.improvementAgent(step)) {
                        return step;
                    }
                }
            }
            // Legacy rows lack the terminal step. The newest top-level activity is the best evidence.
            if (!agents.isEmpty()) {
                ReplayTurn last = agents.getLast();
                return last.parentAgent() == null ? last.agent() : last.parentAgent();
            }
        }
        return agents.isEmpty() ? "screen" : agents.getFirst().agent();
    }

    String render(TokenEstimator estimator, int available, @Nullable String target) {
        // Keep the latest terminal reply and status, then prefer evidence about the stage's target.
        Evidence terminal = this.evidence.stream().filter(item -> item.priority() == 1).max(Comparator
                .comparing((Evidence item) -> this.fallback.equals(item.agent()))
                .thenComparingLong(Evidence::sequence)).orElse(null);
        String focus = target == null ? this.fallback : target;
        List<Evidence> ordered = this.evidence.stream().sorted(Comparator
                .comparingInt((Evidence item) -> item == terminal ? -1
                        : item.priority() == 0 || focus.equals(item.agent()) ? item.priority() : item.priority() + 2)
                .thenComparing(Comparator.comparingLong(Evidence::sequence).reversed())).toList();
        List<Evidence> selected = new ArrayList<>();
        int remaining = available;
        for (Evidence item : ordered) {
            int header = estimator.estimate(item.header() + "\n\n");
            // One cumulative artifact must not crowd out the rest of the replay.
            int allowance = Math.min(remaining - header, Math.max(32, available / 3));
            String text = excerpt(item.text(), estimator, allowance);
            if (!text.isEmpty()) {
                int cost = estimator.estimate(item.header() + text + "\n\n");
                if (cost <= remaining) {
                    selected.add(new Evidence(item.sequence(), item.agent(), item.header(), text, item.priority()));
                    remaining -= cost;
                }
            }
            if (selected.isEmpty() && item == terminal) {
                return "";
            }
        }
        StringBuilder out = new StringBuilder();
        selected.stream().sorted(Comparator.comparingLong(Evidence::sequence)).forEach(item ->
                out.append(item.header()).append(item.text()).append("\n\n"));
        String omitted = "[Additional replay evidence omitted]\n";
        if (!selected.isEmpty() && selected.size() < ordered.size() && estimator.estimate(omitted) <= remaining) {
            out.append(omitted);
        }
        return out.toString();
    }

    private static String excerpt(String text, TokenEstimator estimator, int allowance) {
        if (allowance < 1) {
            return "";
        }
        if (estimator.estimate(text) <= allowance) {
            return text;
        }
        String best = "";
        int low = 1;
        int high = text.length();
        while (low <= high) {
            int size = low + (high - low) / 2;
            int head = size / 2;
            int tail = text.length() - (size - head);
            if (head > 0 && Character.isHighSurrogate(text.charAt(head - 1))) {
                head--;
            }
            if (Character.isLowSurrogate(text.charAt(tail))) {
                tail++;
            }
            String candidate = text.substring(0, head) + CLIPPED + text.substring(tail);
            if (estimator.estimate(candidate) <= allowance) {
                best = candidate;
                low = size + 1;
            }
            else {
                high = size - 1;
            }
        }
        return best;
    }

    record Evidence(long sequence, @Nullable String agent, String header, String text, int priority) {
    }
}
