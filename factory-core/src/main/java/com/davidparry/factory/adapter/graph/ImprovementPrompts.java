package com.davidparry.factory.adapter.graph;

import java.util.List;
import java.util.Objects;

import org.jspecify.annotations.Nullable;

import com.davidparry.factory.adapter.agent.ClasspathAgentPackLoader;
import com.davidparry.factory.adapter.graph.GraphImprovementWorkflow.Draft;
import com.davidparry.factory.adapter.graph.GraphImprovementWorkflow.Review;
import com.davidparry.factory.adapter.graph.GraphImprovementWorkflow.Triage;
import com.davidparry.factory.adapter.improvement.GitHubChangePublisher;
import com.davidparry.factory.adapter.improvement.Replay;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentPack;
import com.davidparry.factory.domain.improvement.ChangeKind;
import com.davidparry.factory.domain.improvement.FileEdit;
import com.davidparry.factory.domain.improvement.Judgment;
import com.davidparry.factory.domain.improvement.ReplayTurn;
import com.davidparry.factory.domain.improvement.TurnKind;

/**
 * What the improvement agents are asked, and the paths a draft may change. The replay leaves out
 * judgments and the improvement agents' own calls, and a draft's files must be an allowlisted
 * change of the kind triage named for the agent it named. Triage, draft and review run on the
 * {@code decision} model role that readiness, the catalog and traceability also run on, so the
 * review is a second pass rather than an independent one, and a code change may edit any class
 * under {@code factory-core/src/main/java/}, the guards included.
 */
final class ImprovementPrompts {

    private final ClasspathAgentPackLoader packs;

    ImprovementPrompts(ClasspathAgentPackLoader packs) {
        this.packs = Objects.requireNonNull(packs, "packs");
    }

    /** The composed system prompt of {@code agent}'s pack, or an instruction to reply in JSON when it has none. */
    String system(AgentId agent) {
        return this.packs.load().stream().filter(pack -> pack.id().equals(agent)).map(AgentPack::composedSystemPrompt)
                .findFirst().orElse("Reply with JSON only.");
    }

    /** The pass as triage reads it: each turn but judgments and improvement calls, then the pass's metrics. */
    static String transcript(List<ReplayTurn> turns, @Nullable String metrics) {
        StringBuilder out = new StringBuilder();
        for (ReplayTurn turn : turns) {
            if (turn.kind() == TurnKind.JUDGMENT || Replay.improvementAgent(turn.agent())) {
                continue;
            }
            out.append(turn.kind()).append(" agent=").append(turn.agent()).append(" attempt=").append(turn.attempt())
                    .append(" model=").append(turn.model()).append('\n').append(turn.payload()).append("\n\n");
        }
        if (metrics != null && !out.toString().contains(metrics)) {
            out.append("METRICS\n").append(metrics).append('\n');
        }
        return out.toString();
    }

    /** The first agent that ran in the pass, or {@code screen} when only the screen did. */
    static String fallback(List<ReplayTurn> turns) {
        for (ReplayTurn turn : turns) {
            if (turn.agent() != null && !turn.agent().isBlank() && !Replay.improvementAgent(turn.agent())
                    && turn.kind() != TurnKind.JUDGMENT && turn.kind() != TurnKind.METRICS
                    && turn.kind() != TurnKind.SCREEN) {
                return turn.agent();
            }
        }
        return "screen";
    }

    static String triage(String replay) {
        return "Replay:\n" + replay;
    }

    String draft(Triage triage, String replay, List<Judgment> prior, @Nullable String rejected) {
        StringBuilder out = new StringBuilder();
        out.append("Target agent: ").append(triage.agent()).append('\n');
        out.append("Change: ").append(triage.kind().code()).append('\n');
        out.append("Why: ").append(triage.suggestion()).append('\n');
        out.append("Allowed paths: ").append(allowed(triage)).append('\n');
        if (rejected != null) {
            out.append("The previous draft was rejected: ").append(rejected).append('\n');
        }
        out.append("\nEarlier judgments of this agent:\n").append(earlier(prior));
        out.append("\nReplay:\n").append(replay);
        return out.toString();
    }

    String review(Triage triage, Draft draft, String replay) {
        StringBuilder out = new StringBuilder();
        out.append("Target agent: ").append(triage.agent()).append('\n');
        out.append("Change: ").append(triage.kind().code()).append('\n');
        out.append("Failure: ").append(triage.suggestion()).append('\n');
        out.append("Allowed paths: ").append(allowed(triage)).append('\n');
        out.append("Draft: ").append(draft.suggestion()).append('\n');
        if (draft.edits().isEmpty()) {
            out.append("Files: none\n");
        }
        else {
            for (FileEdit edit : draft.edits()) {
                out.append("File: ").append(edit.path()).append('\n').append(edit.content()).append('\n');
            }
        }
        out.append("\nReplay:\n").append(replay);
        return out.toString();
    }

    /** Whether review accepted the draft and its files are an allowlisted change of triage's kind. */
    boolean accepted(Triage triage, Draft draft, Review review) {
        return review.accepted() && pathsMatch(triage.agent(), triage.kind(), draft.edits());
    }

    /** Why the draft goes back to be drafted again, for the draft agent's next request. */
    String rejection(Triage triage, Draft draft, Review review) {
        StringBuilder out = new StringBuilder();
        if (!review.accepted() && review.suggestion() != null) {
            out.append(review.suggestion()).append(' ');
        }
        if (!pathsMatch(triage.agent(), triage.kind(), draft.edits())) {
            out.append("The files are not an allowlisted ").append(triage.kind().code()).append(" change for ")
                    .append(triage.agent()).append('.');
        }
        String reason = out.toString().strip();
        return reason.isEmpty() ? "The draft was rejected." : reason;
    }

    /**
     * Whether every file is allowed and in the part of the repository {@code kind} changes. The
     * allowlist already holds each path to a pack {@code .md}, a {@code .java} or an application
     * {@code .yml} file, so the kind only has to name which.
     */
    private boolean pathsMatch(String agent, ChangeKind kind, List<FileEdit> edits) {
        if (!GitHubChangePublisher.allowed(edits)) {
            return false;
        }
        String directory = directory(agent);
        for (FileEdit edit : edits) {
            String path = edit.path();
            boolean ok = switch (kind) {
                case PACK -> path.startsWith("agents/" + agent + "/") || path.startsWith(directory);
                case CODE -> path.startsWith("factory-core/src/main/java/");
                case CONFIGURATION -> path.startsWith("factory-app/src/main/resources/application");
                case INSTRUCTION, NONE -> false;
            };
            if (!ok) {
                return false;
            }
        }
        return true;
    }

    private String allowed(Triage triage) {
        return switch (triage.kind()) {
            case PACK -> {
                String directory = directory(triage.agent());
                yield directory + "system.md or a skill file under " + directory + "skills/";
            }
            case CODE -> "a .java file under factory-core/src/main/java/, other than a guard or other code that"
                    + " checks the factory's work";
            case CONFIGURATION -> "an application yml file under factory-app/src/main/resources/";
            case INSTRUCTION, NONE -> "none";
        };
    }

    private String directory(String agent) {
        return this.packs.packDirectory(new AgentId(agent)).orElse("agents/" + agent + "/");
    }

    private static String earlier(List<Judgment> prior) {
        if (prior.isEmpty()) {
            return "(none)\n";
        }
        StringBuilder out = new StringBuilder();
        for (Judgment judgment : prior) {
            out.append(judgment.verdict().code()).append(' ').append(judgment.changeKind().code()).append('\n')
                    .append(judgment.suggestion()).append('\n');
        }
        return out.toString();
    }
}
