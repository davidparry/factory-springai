package com.davidparry.factory.adapter.improvement;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import com.davidparry.factory.adapter.agent.ClasspathAgentPackLoader;
import com.davidparry.factory.adapter.llm.GuardedChatClientFactory;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentPack;
import com.davidparry.factory.domain.agent.LlmOptions;
import com.davidparry.factory.domain.agent.ModelRole;
import com.davidparry.factory.domain.improvement.ChangeKind;
import com.davidparry.factory.domain.improvement.FileEdit;
import com.davidparry.factory.domain.improvement.ImprovementStore;
import com.davidparry.factory.domain.improvement.ImprovementWorkflow;
import com.davidparry.factory.domain.improvement.Judgment;
import com.davidparry.factory.domain.improvement.LeasedPass;
import com.davidparry.factory.domain.improvement.ReplayTurn;
import com.davidparry.factory.domain.improvement.TurnKind;
import com.davidparry.factory.domain.improvement.Verdict;

/**
 * Runs triage, draft, and review on the decision model, or on
 * {@code factory.models.agents.improvement.*} when that override is set. The calls do not go
 * through the factory run, so they are not recorded and cannot enqueue another pass. A draft whose
 * paths do not belong to the triaged agent is rejected once and drafted again.
 */
public final class ModelImprovementWorkflow implements ImprovementWorkflow {

    private static final Logger log = LoggerFactory.getLogger(ModelImprovementWorkflow.class);

    private final ClasspathAgentPackLoader packs;

    private final ImprovementStore store;

    private final JsonMapper json;

    private final Model model;

    private final Map<AgentId, ChatClient> clients = new ConcurrentHashMap<>();

    private GuardedChatClientFactory chatClients;

    public ModelImprovementWorkflow(GuardedChatClientFactory chatClients, ClasspathAgentPackLoader packs,
            ImprovementStore store, JsonMapper json) {
        this.packs = Objects.requireNonNull(packs, "packs");
        this.store = Objects.requireNonNull(store, "store");
        this.json = Objects.requireNonNull(json, "json");
        this.chatClients = Objects.requireNonNull(chatClients, "chatClients");
        this.model = this::askModel;
    }

    /** A workflow whose model replies are supplied by {@code model}, for tests. */
    ModelImprovementWorkflow(ClasspathAgentPackLoader packs, ImprovementStore store, JsonMapper json, Model model) {
        this.packs = Objects.requireNonNull(packs, "packs");
        this.store = Objects.requireNonNull(store, "store");
        this.json = Objects.requireNonNull(json, "json");
        this.model = Objects.requireNonNull(model, "model");
    }

    @Override
    public Decision decide(LeasedPass pass, List<ReplayTurn> turns) {
        String replay = transcript(turns, pass.metrics());
        Triage triage;
        try {
            triage = triage(ask(AgentId.IMPROVEMENT_TRIAGE, triageUser(replay)));
        }
        catch (RuntimeException ex) {
            log.warn("improvement triage failed ({})", ex.toString());
            return keep(fallback(turns), Verdict.MISSED, ChangeKind.INSTRUCTION,
                    "Triage could not read this pass: " + ex.getClass().getSimpleName());
        }
        if (triage == null) {
            return keep(fallback(turns), Verdict.MISSED, ChangeKind.INSTRUCTION, "Triage did not name an agent.");
        }
        if (!triage.kind().publishable()) {
            return keep(triage.agent(), triage.verdict(), triage.kind(), triage.suggestion());
        }
        try {
            List<Judgment> prior = this.store.recent(new AgentId(triage.agent()), 5);
            Draft draft = draft(triage, replay, prior, null);
            Review review = review(triage, draft, replay);
            if (!accepted(triage, draft, review)) {
                draft = draft(triage, replay, prior, rejection(triage, draft, review));
                review = review(triage, draft, replay);
                if (!accepted(triage, draft, review)) {
                    return new Decision(new Judgment(triage.agent(), triage.verdict(), ChangeKind.INSTRUCTION,
                            text(review.suggestion(), draft.suggestion(), triage.suggestion()), draft.edits(), null),
                            false);
                }
            }
            return new Decision(new Judgment(triage.agent(), triage.verdict(), triage.kind(),
                    text(review.suggestion(), draft.suggestion(), triage.suggestion()), draft.edits(), null), true);
        }
        catch (RuntimeException ex) {
            log.warn("improvement draft failed for {} ({})", triage.agent(), ex.toString());
            return keep(triage.agent(), triage.verdict(), ChangeKind.INSTRUCTION,
                    "The improvement workflow could not draft this pass: " + ex.getClass().getSimpleName());
        }
    }

    private boolean accepted(Triage triage, Draft draft, Review review) {
        return review.accepted() && pathsMatch(triage.agent(), triage.kind(), draft.edits());
    }

    private String rejection(Triage triage, Draft draft, Review review) {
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

    private boolean pathsMatch(String agent, ChangeKind kind, List<FileEdit> edits) {
        if (!GitHubChangePublisher.allowed(edits)) {
            return false;
        }
        String directory = this.packs.packDirectory(new AgentId(agent)).orElse("agents/" + agent + "/");
        for (FileEdit edit : edits) {
            String path = edit.path();
            boolean ok = switch (kind) {
                case PACK -> path.endsWith(".md")
                        && (path.startsWith("agents/" + agent + "/") || path.startsWith(directory));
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

    private Draft draft(Triage triage, String replay, List<Judgment> prior, String rejected) {
        String reply = ask(AgentId.IMPROVEMENT_DRAFT, draftUser(triage, replay, prior, rejected));
        return parseDraft(reply);
    }

    private Review review(Triage triage, Draft draft, String replay) {
        String reply = ask(AgentId.IMPROVEMENT_REVIEW, reviewUser(triage, draft, replay));
        return parseReview(reply);
    }

    private String ask(AgentId agent, String user) {
        String reply = this.model.ask(agent, system(agent), user);
        if (reply == null || reply.isBlank()) {
            throw new IllegalStateException("empty reply");
        }
        return reply;
    }

    private String askModel(AgentId agent, String system, String user) {
        return client(agent).prompt().system(system).user(user).call().content();
    }

    private ChatClient client(AgentId agent) {
        return this.clients.computeIfAbsent(agent, id -> {
            var model = this.chatClients.candidates(id, ModelRole.DECISION, LlmOptions.none()).getFirst();
            return this.chatClients.builderFor(model).build();
        });
    }

    private String system(AgentId agent) {
        return this.packs.load().stream().filter(pack -> pack.id().equals(agent)).map(AgentPack::composedSystemPrompt)
                .findFirst().orElse("Reply with JSON only.");
    }

    private Triage triage(String reply) {
        JsonNode node = json(reply);
        if (node == null) {
            return null;
        }
        String agent = text(node, "agent");
        if (agent == null || agent.isBlank() || new AgentId(agent).improvement()) {
            return null;
        }
        Verdict verdict = verdict(text(node, "verdict"));
        ChangeKind kind = kind(text(node, "changeKind"));
        return new Triage(agent, verdict, kind, text(text(node, "suggestion"), "Triage gave no suggestion."));
    }

    private Draft parseDraft(String reply) {
        JsonNode node = json(reply);
        if (node == null) {
            return new Draft("The draft reply was not JSON.", List.of());
        }
        return new Draft(text(text(node, "suggestion"), "The draft gave no suggestion."), files(node));
    }

    private Review parseReview(String reply) {
        JsonNode node = json(reply);
        if (node == null) {
            return new Review(false, "The review reply was not JSON.");
        }
        JsonNode accepted = node.get("accepted");
        boolean yes = accepted != null && !accepted.isNull()
                && (accepted.isBoolean() ? accepted.asBoolean() : "true".equalsIgnoreCase(accepted.asString()));
        return new Review(yes, text(node, "suggestion"));
    }

    private JsonNode json(String reply) {
        if (reply == null) {
            return null;
        }
        int start = reply.indexOf('{');
        int end = reply.lastIndexOf('}');
        if (start < 0 || end <= start) {
            return null;
        }
        try {
            return this.json.readTree(reply.substring(start, end + 1));
        }
        catch (RuntimeException ex) {
            return null;
        }
    }

    private static List<FileEdit> files(JsonNode node) {
        JsonNode files = node.get("files");
        if (files == null || !files.isArray()) {
            return List.of();
        }
        List<FileEdit> edits = new ArrayList<>();
        for (JsonNode file : files) {
            String path = text(file, "path");
            String content = text(file, "content");
            if (path != null && content != null) {
                edits.add(new FileEdit(path, content));
            }
        }
        return List.copyOf(edits);
    }

    private String triageUser(String replay) {
        return "Replay:\n" + replay;
    }

    private String draftUser(Triage triage, String replay, List<Judgment> prior, String rejected) {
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

    private String reviewUser(Triage triage, Draft draft, String replay) {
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

    private String allowed(Triage triage) {
        return switch (triage.kind()) {
            case PACK -> {
                String directory = this.packs.packDirectory(new AgentId(triage.agent()))
                        .orElse("agents/" + triage.agent() + "/");
                yield directory + "system.md or a skill file under " + directory + "skills/";
            }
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

    private static String transcript(List<ReplayTurn> turns, String metrics) {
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

    private static String fallback(List<ReplayTurn> turns) {
        for (ReplayTurn turn : turns) {
            if (turn.agent() != null && !turn.agent().isBlank() && !Replay.improvementAgent(turn.agent())
                    && turn.kind() != TurnKind.JUDGMENT && turn.kind() != TurnKind.METRICS
                    && turn.kind() != TurnKind.SCREEN) {
                return turn.agent();
            }
        }
        return "screen";
    }

    private static Decision keep(String agent, Verdict verdict, ChangeKind kind, String suggestion) {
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

    private static String text(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value == null || value.isNull() ? null : value.asString();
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

    private record Triage(String agent, Verdict verdict, ChangeKind kind, String suggestion) {
    }

    private record Draft(String suggestion, List<FileEdit> edits) {
    }

    private record Review(boolean accepted, String suggestion) {
    }

    /** One model call for an improvement agent. */
    @FunctionalInterface
    interface Model {

        String ask(AgentId agent, String system, String user);
    }
}
