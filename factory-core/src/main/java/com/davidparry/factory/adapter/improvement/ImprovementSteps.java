package com.davidparry.factory.adapter.improvement;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.embabel.agent.api.common.workflow.loop.Feedback;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.improvement.ChangeKind;
import com.davidparry.factory.domain.improvement.FileEdit;
import com.davidparry.factory.domain.improvement.ImprovementStore;
import com.davidparry.factory.domain.improvement.ImprovementWorkflow.Decision;
import com.davidparry.factory.domain.improvement.Judgment;
import com.davidparry.factory.domain.improvement.Verdict;

/**
 * Triage, draft and review for one stopped pass: triage names the agent that failed and the kind of
 * change, a publishable change is drafted and reviewed, and a draft the review or the path allowlist
 * rejects is drafted once more with the rejection. Each step's reply is a typed object from its
 * model, asked through {@link Model}.
 */
public final class ImprovementSteps {

    static final String PROMPTS = "factory-core/src/main/resources/prompts/";

    private static final Logger log = LoggerFactory.getLogger(ImprovementSteps.class);

    private final ImprovementStore store;

    public ImprovementSteps(ImprovementStore store) {
        this.store = Objects.requireNonNull(store, "store");
    }

    /**
     * What triage, draft and review decide about {@code input}: {@code loop} drafts until a draft is
     * accepted or its tries run out, and returns the best.
     */
    public Decision judge(ImprovementCase input, Model model, DraftLoop loop) {
        Triage triage;
        try {
            triage = model.ask(AgentId.IMPROVEMENT_TRIAGE, Triage.class, "Replay:\n" + input.replay());
        }
        catch (RuntimeException ex) {
            log.warn("improvement triage failed ({})", ex.toString());
            return keep(input.fallbackAgent(), Verdict.MISSED, ChangeKind.INSTRUCTION,
                    "Triage could not read this pass: " + ex.getClass().getSimpleName());
        }
        if (triage == null || triage.agent() == null || triage.agent().isBlank()
                || new AgentId(triage.agent()).improvement()) {
            return keep(input.fallbackAgent(), Verdict.MISSED, ChangeKind.INSTRUCTION, "Triage did not name an agent.");
        }
        String agent = triage.agent();
        Verdict verdict = verdict(triage.verdict());
        ChangeKind kind = kind(triage.changeKind());
        String why = text(triage.suggestion(), "Triage gave no suggestion.");
        if (!kind.publishable()) {
            return keep(agent, verdict, kind, why);
        }
        try {
            List<Judgment> prior = this.store.recent(new AgentId(agent), 5);
            Map<Draft, Checked> checked = new IdentityHashMap<>();
            Draft best = loop.run(
                    rejected -> model.ask(AgentId.IMPROVEMENT_DRAFT, Draft.class,
                            draftMessage(agent, kind, why, input.replay(), prior, rejected)),
                    draft -> {
                        Checked check = check(model, agent, kind, why, draft, input.replay());
                        checked.put(draft, check);
                        return check;
                    });
            Checked check = checked.get(best);
            String suggestion = text(check == null ? null : check.suggestion(), best.suggestion(), why);
            if (check == null || !check.accepted()) {
                return new Decision(new Judgment(agent, verdict, ChangeKind.INSTRUCTION, suggestion, edits(best), null),
                        false);
            }
            return new Decision(new Judgment(agent, verdict, kind, suggestion, edits(best), null), true);
        }
        catch (RuntimeException ex) {
            log.warn("improvement draft failed for {} ({})", agent, ex.toString());
            return keep(agent, verdict, ChangeKind.INSTRUCTION,
                    "The improvement workflow could not draft this pass: " + ex.getClass().getSimpleName());
        }
    }

    /** The review's reply on {@code draft}, held to the path allowlist as well. */
    private Checked check(Model model, String agent, ChangeKind kind, String why, Draft draft, String replay) {
        StringBuilder out = new StringBuilder();
        out.append("Target agent: ").append(agent).append('\n');
        out.append("Change: ").append(kind.code()).append('\n');
        out.append("Failure: ").append(why).append('\n');
        out.append("Allowed paths: ").append(allowed(agent, kind)).append('\n');
        out.append("Draft: ").append(draft.suggestion()).append('\n');
        List<FileEdit> edits = edits(draft);
        if (edits.isEmpty()) {
            out.append("Files: none\n");
        }
        for (FileEdit edit : edits) {
            out.append("File: ").append(edit.path()).append('\n').append(edit.content()).append('\n');
        }
        out.append("\nReplay:\n").append(replay);
        Review review = model.ask(AgentId.IMPROVEMENT_REVIEW, Review.class, out.toString());
        boolean reviewed = Boolean.TRUE.equals(review.accepted());
        boolean paths = pathsMatch(agent, kind, edits);
        StringBuilder rejection = new StringBuilder();
        if (!reviewed && review.suggestion() != null) {
            rejection.append(review.suggestion()).append(' ');
        }
        if (!paths) {
            rejection.append("The files are not an allowlisted ").append(kind.code()).append(" change for ").append(agent)
                    .append('.');
        }
        String reason = rejection.toString().strip();
        return new Checked(reviewed && paths, review.suggestion(),
                reviewed && paths ? null : reason.isEmpty() ? "The draft was rejected." : reason);
    }

    private static String draftMessage(String agent, ChangeKind kind, String why, String replay, List<Judgment> prior,
            String rejected) {
        StringBuilder out = new StringBuilder();
        out.append("Target agent: ").append(agent).append('\n');
        out.append("Change: ").append(kind.code()).append('\n');
        out.append("Why: ").append(why).append('\n');
        out.append("Allowed paths: ").append(allowed(agent, kind)).append('\n');
        if (rejected != null) {
            out.append("The previous draft was rejected: ").append(rejected).append('\n');
        }
        out.append("\nEarlier judgments of this agent:\n").append(earlier(prior));
        out.append("\nReplay:\n").append(replay);
        return out.toString();
    }

    /** Every path is one the publisher allows, and one this kind of change for {@code agent} may touch. */
    static boolean pathsMatch(String agent, ChangeKind kind, List<FileEdit> edits) {
        if (!GitHubChangePublisher.allowed(edits)) {
            return false;
        }
        for (FileEdit edit : edits) {
            String path = edit.path();
            boolean ok = switch (kind) {
                case PACK -> path.equals(PROMPTS + agent + ".jinja") || path.equals(PROMPTS + agent + ".system.jinja");
                case CODE -> path.startsWith("factory-core/src/main/java/") && path.endsWith(".java");
                case CONFIGURATION -> path.startsWith("factory-app/src/main/resources/application")
                        && path.endsWith(".yml");
                case INSTRUCTION, NONE -> false;
            };
            if (!ok) {
                return false;
            }
        }
        return true;
    }

    private static String allowed(String agent, ChangeKind kind) {
        return switch (kind) {
            case PACK -> PROMPTS + agent + ".jinja or " + PROMPTS + agent + ".system.jinja";
            case CODE -> "a .java file under factory-core/src/main/java/";
            case CONFIGURATION -> "an application yml file under factory-app/src/main/resources/";
            case INSTRUCTION, NONE -> "none";
        };
    }

    private static String earlier(List<Judgment> prior) {
        if (prior == null || prior.isEmpty()) {
            return "(none)\n";
        }
        StringBuilder out = new StringBuilder();
        for (Judgment judgment : prior) {
            out.append(judgment.verdict().code()).append(' ').append(judgment.changeKind().code()).append('\n')
                    .append(judgment.suggestion()).append('\n');
        }
        return out.toString();
    }

    private static List<FileEdit> edits(Draft draft) {
        List<FileEdit> edits = new ArrayList<>();
        if (draft.files() != null) {
            for (DraftFile file : draft.files()) {
                if (file != null && file.path() != null && file.content() != null) {
                    edits.add(new FileEdit(file.path(), file.content()));
                }
            }
        }
        return List.copyOf(edits);
    }

    static Decision keep(String agent, Verdict verdict, ChangeKind kind, String suggestion) {
        return new Decision(new Judgment(agent, verdict, kind, suggestion, List.of(), null), true);
    }

    private static Verdict verdict(String code) {
        try {
            return Verdict.parse(code);
        }
        catch (RuntimeException ex) {
            return Verdict.MISSED;
        }
    }

    private static ChangeKind kind(String code) {
        try {
            return ChangeKind.parse(code);
        }
        catch (RuntimeException ex) {
            return ChangeKind.INSTRUCTION;
        }
    }

    private static String text(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }

    private static String text(String first, String second, String third) {
        if (first != null && !first.isBlank()) {
            return first;
        }
        if (second != null && !second.isBlank()) {
            return second;
        }
        return text(third, "The improvement workflow gave no suggestion.");
    }

    /** Triage's reply: the agent that failed, how it did, and the kind of change that would fix it. */
    public record Triage(String agent, String verdict, String changeKind, String suggestion) {
    }

    /** One drafted file, written whole. */
    public record DraftFile(String path, String content) {
    }

    /** The draft's reply: what the files now say and why, and the files. */
    public record Draft(String suggestion, List<DraftFile> files) {
    }

    /** The review's reply: whether the draft fixes the failure, and why. */
    public record Review(Boolean accepted, String suggestion) {
    }

    /**
     * A draft's check: whether the review accepted it and every path is allowed, the review's
     * suggestion, and the rejection the next draft answers. Its score is 1 when accepted, else 0.
     */
    public record Checked(boolean accepted, String suggestion, String rejection) implements Feedback {

        @Override
        public double getScore() {
            return this.accepted ? 1.0 : 0.0;
        }
    }

    /**
     * Drafts until a check accepts a draft or the tries run out, then returns the best draft. Each
     * draft after the first is given the rejection of the one before.
     */
    @FunctionalInterface
    public interface DraftLoop {

        Draft run(Function<String, Draft> draft, Function<Draft, Checked> check);

        /** At most {@code tries} drafts, in this thread, keeping the first accepted or else the first. */
        static DraftLoop upTo(int tries) {
            return (draft, check) -> {
                Draft first = null;
                String rejected = null;
                for (int i = 0; i < tries; i++) {
                    Draft next = draft.apply(rejected);
                    first = first == null ? next : first;
                    Checked checked = check.apply(next);
                    if (checked.accepted()) {
                        return next;
                    }
                    rejected = checked.rejection();
                }
                return first;
            };
        }
    }

    /** One typed reply from an improvement agent's model, given its template's message. */
    @FunctionalInterface
    public interface Model {

        <T> T ask(AgentId agent, Class<T> type, String message);
    }
}
