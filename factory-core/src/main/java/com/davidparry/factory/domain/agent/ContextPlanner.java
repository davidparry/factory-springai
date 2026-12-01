package com.davidparry.factory.domain.agent;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.davidparry.factory.domain.memory.MemoryEntry;
import com.davidparry.factory.domain.memory.MemoryRead;
import com.davidparry.factory.domain.memory.ReadOrder;
import com.davidparry.factory.domain.memory.ReadPriority;
import com.davidparry.factory.domain.model.TokenEstimator;

/**
 * Builds the user message the model sees: memory that fits the budget, then the task input, then
 * any note on why the previous attempt failed.
 *
 * <ol>
 * <li>Candidates are the visible, non-blank entries each read draws (the newest for a latest read,
 * all of them for an all read), then any extra candidates such as long-term memories.</li>
 * <li>Required entries go in first. If they cannot all fit, the step fails: required memory is
 * never cut silently.</li>
 * <li>If every preferred and optional entry also fits, they all go in. Otherwise the previous
 * attempt's choice is reused while the candidates are unchanged, or the selector may choose among
 * them; a choice that names an unknown entry, does not fit or is not confident enough is ignored,
 * and the deterministic fill decides instead: preferred before optional, reads in pack order, and
 * each read's entries in its order (newest first unless the pack says otherwise), skipping whatever
 * no longer fits.</li>
 * <li>Each read's kept entries are shown oldest first under {@code ## Memory: <slice>}, extra
 * candidates after them, then a note naming what was left out, then the task and any retry
 * note.</li>
 * </ol>
 */
public final class ContextPlanner {

    /** The blank line between two entries. */
    static final int ENTRY_OVERHEAD = 2;

    /** A {@code ## Memory: <slice>} heading. */
    static final int SECTION_OVERHEAD = 8;

    /** Room kept for the omitted-memory note whenever something is left out. */
    static final int NOTE_RESERVE = 96;

    private final TokenEstimator estimator;

    private final MemorySelector selector;

    public ContextPlanner(TokenEstimator estimator, MemorySelector selector) {
        this.estimator = Objects.requireNonNull(estimator, "estimator");
        this.selector = selector == null ? MemorySelector.none() : selector;
    }

    /**
     * Plans the prompt for {@code request}, or throws a {@code context-budget}
     * {@link StepFailureException} when the task or the required memory cannot fit.
     */
    public ContextPlan plan(ContextRequest request) {
        Objects.requireNonNull(request, "request");
        int taskTokens = this.estimator.estimate(request.closing());
        int available = request.budget().availableForMemory(taskTokens);
        if (available < 0) {
            throw refused("the task input needs about %d tokens but only %d are left after the system prompt and the reserve"
                    .formatted(taskTokens, available + taskTokens));
        }
        List<ContextCandidate> candidates = gather(request);
        String fingerprint = fingerprint(candidates);
        List<ContextCandidate> required = candidates.stream()
                .filter(candidate -> candidate.priority() == ReadPriority.REQUIRED)
                .toList();
        int requiredTokens = cost(required);
        if (requiredTokens > available) {
            throw refused("required memory needs about %d tokens but only %d are left for memory".formatted(
                    requiredTokens, available));
        }
        List<ContextCandidate> eligible = eligible(candidates);
        if (cost(candidates) <= available) {
            return render(request, candidates, candidates, taskTokens, ContextPlan.Outcome.FIT, fingerprint, null);
        }
        int room = Math.max(0, available - NOTE_RESERVE - requiredTokens);
        Map<String, ContextCandidate> offered = eligible.stream()
                .collect(Collectors.toMap(ContextCandidate::id, Function.identity(), (a, b) -> a, LinkedHashMap::new));
        Optional<ContextSelection> chosen = reusable(request, fingerprint, offered, room)
                .or(() -> this.selector.select(request.agent(), request.task(), eligible, room)
                        .filter(selection -> selection.acceptableFor(offered, room)));
        if (chosen.isPresent()) {
            List<ContextCandidate> kept = new ArrayList<>(required);
            Set<String> ids = Set.copyOf(chosen.get().ids());
            eligible.stream().filter(candidate -> ids.contains(candidate.id())).forEach(kept::add);
            return render(request, candidates, kept, taskTokens, ContextPlan.Outcome.SELECTED, fingerprint,
                    chosen.get());
        }
        List<ContextCandidate> kept = new ArrayList<>(required);
        for (ContextCandidate candidate : eligible) {
            List<ContextCandidate> tried = new ArrayList<>(kept);
            tried.add(candidate);
            if (cost(tried) - requiredTokens <= room) {
                kept = tried;
            }
        }
        return render(request, candidates, kept, taskTokens, ContextPlan.Outcome.FALLBACK, fingerprint, null);
    }

    /** Tokens these candidates take in the prompt, headings included. */
    public static int cost(List<ContextCandidate> candidates) {
        int sections = (int) candidates.stream().map(ContextCandidate::section).distinct().count();
        return candidates.stream().mapToInt(ContextCandidate::tokens).sum() + sections * SECTION_OVERHEAD;
    }

    private Optional<ContextSelection> reusable(ContextRequest request, String fingerprint,
            Map<String, ContextCandidate> offered, int room) {
        if (request.prior() == null || !fingerprint.equals(request.priorFingerprint())) {
            return Optional.empty();
        }
        return Optional.of(request.prior()).filter(selection -> selection.acceptableFor(offered, room));
    }

    /**
     * An entry that only repeats the task, such as the requirements a step was handed, is left out,
     * and so is an extra candidate that repeats a board entry.
     */
    private List<ContextCandidate> gather(ContextRequest request) {
        String task = request.task().strip();
        List<ContextCandidate> candidates = new ArrayList<>();
        for (MemoryRead read : request.reads()) {
            List<MemoryEntry> entries = switch (read.mode()) {
                case LATEST -> request.memory().latest(request.work(), read.slice()).stream().toList();
                case ALL -> request.memory().visible(request.work(), read.slice());
            };
            List<MemoryEntry> drawn = entries.stream()
                    .filter(entry -> !entry.payload().isBlank() && !entry.payload().strip().equals(task))
                    .toList();
            Comparator<MemoryEntry> order = Comparator.comparingLong(MemoryEntry::sequence);
            for (MemoryEntry entry : drawn.stream()
                    .sorted(read.order() == ReadOrder.NEWEST_FIRST ? order.reversed() : order)
                    .toList()) {
                String text = entry.payload().strip();
                candidates.add(new ContextCandidate("e" + entry.sequence(), read.slice().value(), text,
                        read.priority(), entry.sequence(), this.estimator.estimate(text) + ENTRY_OVERHEAD));
            }
        }
        Set<String> shown = candidates.stream().map(ContextCandidate::text).collect(Collectors.toSet());
        shown.add(task);
        for (ContextCandidate extra : request.extra()) {
            if (shown.add(extra.text().strip())) {
                candidates.add(extra);
            }
        }
        return List.copyOf(candidates);
    }

    /** Preferred before optional; within a tier, the order the candidates were gathered in. */
    private static List<ContextCandidate> eligible(List<ContextCandidate> candidates) {
        List<ContextCandidate> eligible = new ArrayList<>();
        for (ReadPriority tier : List.of(ReadPriority.PREFERRED, ReadPriority.OPTIONAL)) {
            candidates.stream().filter(candidate -> candidate.priority() == tier).forEach(eligible::add);
        }
        return eligible;
    }

    private ContextPlan render(ContextRequest request, List<ContextCandidate> candidates,
            List<ContextCandidate> kept, int taskTokens, ContextPlan.Outcome outcome, String fingerprint,
            ContextSelection selection) {
        Set<String> keptIds = kept.stream().map(ContextCandidate::id).collect(Collectors.toSet());
        Map<String, List<ContextCandidate>> sections = new LinkedHashMap<>();
        for (ContextCandidate candidate : candidates) {
            sections.computeIfAbsent(candidate.section(), section -> new ArrayList<>());
            if (keptIds.contains(candidate.id())) {
                sections.get(candidate.section()).add(candidate);
            }
        }
        StringBuilder message = new StringBuilder();
        for (Map.Entry<String, List<ContextCandidate>> section : sections.entrySet()) {
            if (section.getValue().isEmpty()) {
                continue;
            }
            message.append("## Memory: ").append(section.getKey()).append('\n')
                    .append(section.getValue().stream()
                            .sorted(Comparator.comparingLong(ContextCandidate::position))
                            .map(ContextCandidate::text)
                            .collect(Collectors.joining("\n\n")))
                    .append("\n\n");
        }
        List<ContextCandidate> left = candidates.stream().filter(candidate -> !keptIds.contains(candidate.id()))
                .toList();
        if (!left.isEmpty()) {
            message.append(omittedNote(left, request.boardTools()));
        }
        message.append(request.closing());
        return new ContextPlan(message.toString(), kept.stream().map(ContextCandidate::id).toList(),
                left.stream().map(ContextCandidate::id).toList(), cost(kept)
                        + (left.isEmpty() ? 0 : this.estimator.estimate(omittedNote(left, request.boardTools()))),
                taskTokens, outcome, fingerprint, selection);
    }

    private static String omittedNote(List<ContextCandidate> left, boolean boardTools) {
        Map<String, Set<String>> bySection = new LinkedHashMap<>();
        for (ContextCandidate candidate : left) {
            bySection.computeIfAbsent(candidate.section(), section -> new LinkedHashSet<>()).add(candidate.id());
        }
        String listed = bySection.entrySet().stream()
                .map(section -> section.getKey() + " " + String.join(", ", section.getValue()))
                .collect(Collectors.joining("; "));
        return "## Omitted memory\nLeft out to fit the context window: " + listed + "."
                + (boardTools ? " Fetch a board entry with boardGet, giving the number after the e." : "") + "\n\n";
    }

    /** Names the competition, not the room: a reused selection is checked against the room it gets. */
    private static String fingerprint(List<ContextCandidate> candidates) {
        StringBuilder key = new StringBuilder();
        for (ContextCandidate candidate : candidates) {
            key.append('|').append(candidate.id()).append(':').append(candidate.priority()).append(':')
                    .append(candidate.tokens());
        }
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(key.toString().getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest, 0, 8);
        }
        catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 is unavailable", ex);
        }
    }

    private static StepFailureException refused(String detail) {
        return new StepFailureException(new StepFailure.Fatal(ReasonCode.CONTEXT_BUDGET, detail));
    }
}
