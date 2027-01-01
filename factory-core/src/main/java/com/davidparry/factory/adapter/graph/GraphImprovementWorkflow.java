package com.davidparry.factory.adapter.graph;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Supplier;

import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.agent.Agent;
import org.springframework.ai.agent.ExecutionContext;
import org.springframework.ai.agent.ExecutionContextPropagation;
import org.springframework.ai.agent.chatclient.ChatClientAgent;
import org.springframework.ai.agent.graph.GraphAgent;
import org.springframework.ai.agent.graph.NodeInterceptor;
import org.springframework.ai.agent.graph.builtins.AgentNodes;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.converter.BeanOutputConverter;
import org.springframework.ai.graph.Graph;
import org.springframework.ai.graph.Node;

import tools.jackson.core.JacksonException;

import com.davidparry.factory.adapter.agent.ClasspathAgentPackLoader;
import com.davidparry.factory.adapter.agent.ContextSettings;
import com.davidparry.factory.adapter.llm.GuardedChatClientFactory;
import com.davidparry.factory.adapter.llm.ResolvedModel;
import com.davidparry.factory.adapter.llm.TokenEstimators;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.FailureClassifier;
import com.davidparry.factory.domain.agent.LlmOptions;
import com.davidparry.factory.domain.agent.ModelRole;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.agent.StepFailureException;
import com.davidparry.factory.domain.improvement.ChangeKind;
import com.davidparry.factory.domain.improvement.FileEdit;
import com.davidparry.factory.domain.improvement.ImprovementStore;
import com.davidparry.factory.domain.improvement.ImprovementWorkflow;
import com.davidparry.factory.domain.improvement.Judgment;
import com.davidparry.factory.domain.improvement.LeasedPass;
import com.davidparry.factory.domain.improvement.ReplayTurn;
import com.davidparry.factory.domain.improvement.Verdict;
import com.davidparry.factory.domain.model.ContextBudget;
import com.davidparry.factory.domain.model.TokenEstimator;

/**
 * Judges a pass on a Spring AI Agent graph. Triage, draft and review are {@link ChatClientAgent}
 * subagents on the decision model, or on {@code factory.models.agents.improvement.*} when that
 * override is set, and their replies are read as structured output. They run isolated, so a pass
 * keeps no conversation and its board stays the only history, and their calls do not go through the
 * factory run, so they are not recorded and cannot enqueue another pass. A draft that review or the
 * allowlist rejects is drafted and reviewed once more, by a second pair of nodes. A node that cannot
 * go on decides the pass, and the graph ends at the first decision.
 */
public final class GraphImprovementWorkflow implements ImprovementWorkflow {

    private static final Logger log = LoggerFactory.getLogger(GraphImprovementWorkflow.class);

    private static final String TRIAGE = "triage";

    private static final int EARLIER_JUDGMENTS = 5;

    private final ImprovementStore store;

    private final ImprovementPrompts prompts;

    private final Function<AgentId, StageModel> models;

    private final Subagent<TriageReply> triage = new Subagent<>(AgentId.IMPROVEMENT_TRIAGE, TriageReply.class);

    private final Subagent<DraftReply> draft = new Subagent<>(AgentId.IMPROVEMENT_DRAFT, DraftReply.class);

    private final Subagent<ReviewReply> review = new Subagent<>(AgentId.IMPROVEMENT_REVIEW, ReviewReply.class);

    private final GraphAgent<State, State> graph;

    public GraphImprovementWorkflow(GuardedChatClientFactory chatClients, ClasspathAgentPackLoader packs,
            ImprovementStore store, TokenEstimators estimators, ContextSettings settings, FailureClassifier failures) {
        this(packs, store, agent -> {
            ResolvedModel model = chatClients.candidates(agent, ModelRole.DECISION, LlmOptions.none()).getFirst();
            return new StageModel(() -> chatClients.builderFor(model), estimators.forModel(model),
                    model.profile().usable(), model.maxTokens() + settings.safetyMarginTokens());
        }, failures);
    }

    /** A workflow whose agents' chat clients come from {@code clients}, for the agent bench and tests. */
    public GraphImprovementWorkflow(ClasspathAgentPackLoader packs, ImprovementStore store,
            Function<AgentId, ChatClient.Builder> clients) {
        this(packs, store, agent -> new StageModel(() -> clients.apply(agent), String::length,
                ContextBudget.unbounded().usable(), 0), error -> new StepFailure.Fatal(ReasonCode.UNEXPECTED, ""));
    }

    GraphImprovementWorkflow(ClasspathAgentPackLoader packs, ImprovementStore store,
            Function<AgentId, StageModel> models, FailureClassifier failures) {
        this.store = Objects.requireNonNull(store, "store");
        this.prompts = new ImprovementPrompts(packs);
        this.models = Objects.requireNonNull(models, "models");
        this.graph = GraphAgent.builder(graph()).interceptor(new Fallbacks(failures)).build();
    }

    @Override
    public Decision decide(LeasedPass pass, List<ReplayTurn> turns) {
        State start = State.of(ImprovementReplay.of(turns, pass.metrics(), pass.status()));
        return Objects.requireNonNull(this.graph.result(start).output().decision(), "the pass was not decided");
    }

    private Graph<State, State> graph() {
        List<Node<State, State>> nodes = List.of(node(TRIAGE, this::triage),
                node("prior", (state, context) -> state.withPrior(
                        this.store.recent(new AgentId(state.triaged().agent()), EARLIER_JUDGMENTS))),
                node("draft", this::draft), node("review", this::review), node("accept", this::accept),
                node("redraft", this::draft), node("rereview", this::review), node("settle", this::settle));
        return Graph.builder().inputType(State.class).outputType(State.class).build(graph -> {
            graph.edge(graph.start, nodes.getFirst());
            for (int i = 1; i < nodes.size(); i++) {
                graph.conditionalEdge(nodes.get(i - 1), graph.end, State::decided).edge(nodes.get(i - 1), nodes.get(i));
            }
            graph.edge(nodes.getLast(), graph.end);
        });
    }

    private State triage(State state, ExecutionContext context) {
        Triage triage = Triage.of(this.triage.ask(ImprovementPrompts.triage(""), state.replay(), null, context));
        if (triage == null) {
            return state.decided(keep(state.replay().fallback(), Verdict.MISSED,
                    ChangeKind.INSTRUCTION, "Triage did not name an agent."));
        }
        if (!triage.kind().publishable()) {
            return state.decided(keep(triage.agent(), triage.verdict(), triage.kind(), triage.suggestion()));
        }
        return state.withTriage(triage);
    }

    private State draft(State state, ExecutionContext context) {
        String request = this.prompts.draft(state.triaged(), "", state.prior(), state.rejected());
        Draft draft;
        try {
            draft = Draft.of(this.draft.ask(request, state.replay(), state.triaged().agent(), context));
        }
        catch (JacksonException ex) {
            draft = new Draft("The draft reply was not JSON.", List.of());
        }
        return state.withDraft(draft);
    }

    private State review(State state, ExecutionContext context) {
        String request = this.prompts.review(state.triaged(), state.drafted(), "");
        Review review;
        try {
            review = Review.of(this.review.ask(request, state.replay(), state.triaged().agent(), context));
        }
        catch (JacksonException ex) {
            review = new Review(false, "The review reply was not JSON.");
        }
        return state.withReview(review);
    }

    private State accept(State state, ExecutionContext context) {
        if (this.prompts.accepted(state.triaged(), state.drafted(), state.reviewed())) {
            return state.decided(judged(state, state.triaged().kind(), true));
        }
        return state.withRejection(this.prompts.rejection(state.triaged(), state.drafted(), state.reviewed()));
    }

    private State settle(State state, ExecutionContext context) {
        boolean accepted = this.prompts.accepted(state.triaged(), state.drafted(), state.reviewed());
        return state.decided(judged(state, accepted ? state.triaged().kind() : ChangeKind.INSTRUCTION, accepted));
    }

    /** The judgment of the reviewed draft, in review's words or, when review gave none, the draft's. */
    private static Decision judged(State state, ChangeKind kind, boolean accepted) {
        Triage triage = state.triaged();
        Draft draft = state.drafted();
        return new Decision(new Judgment(triage.agent(), triage.verdict(), kind,
                text(state.reviewed().suggestion(), draft.suggestion()), draft.edits(), null), accepted);
    }

    private static Decision keep(String agent, Verdict verdict, ChangeKind kind, String suggestion) {
        return new Decision(new Judgment(agent, verdict, kind, suggestion, List.of(), null), true);
    }

    private static Node<State, State> node(String name, BiFunction<State, ExecutionContext, State> action) {
        return AgentNodes.builder(name).inputType(State.class).outputType(State.class).action(action).build();
    }

    private static String text(@Nullable String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }

    /**
     * One improvement agent, built on its first call, so a process that judges no pass resolves no
     * model. A reply with no text fails the call.
     */
    private final class Subagent<R> {

        private final AgentId id;

        private final Class<R> reply;

        private final AtomicReference<StageModel> model = new AtomicReference<>();

        private final AtomicReference<String> system = new AtomicReference<>();

        private final AtomicReference<String> format = new AtomicReference<>();

        private final AtomicReference<Agent<String, R>> agent = new AtomicReference<>();

        Subagent(AgentId id, Class<R> reply) {
            this.id = id;
            this.reply = reply;
        }

        R ask(String prefix, ImprovementReplay replay, @Nullable String target, ExecutionContext context) {
            StageModel model = this.model.updateAndGet(current ->
                    current == null ? GraphImprovementWorkflow.this.models.apply(this.id) : current);
            String system = this.system.updateAndGet(current ->
                    current == null ? GraphImprovementWorkflow.this.prompts.system(this.id) : current);
            String format = this.format.updateAndGet(current ->
                    current == null ? new BeanOutputConverter<>(this.reply).getFormat() : current);
            TokenEstimator estimator = model.estimator();
            // The isolated ChatClientAgent sends a system and user message with the output format on the user message.
            ContextBudget budget = new ContextBudget(model.usable(), 8 + estimator.estimate(system)
                    + estimator.estimate(format), model.reserved());
            int remaining = budget.availableForMemory(estimator.estimate(prefix));
            if (remaining < 0) {
                throw new ContextExhausted();
            }
            String compacted = replay.render(estimator, remaining, target);
            String request = prefix + compacted;
            if ((compacted.isEmpty() && !replay.evidence().isEmpty())
                    || budget.availableForMemory(estimator.estimate(request)) < 0) {
                throw new ContextExhausted();
            }
            return this.agent.updateAndGet(built -> built != null ? built : build())
                    .nestedResult(request, context, this.id.value(), ExecutionContextPropagation.ISOLATED).output();
        }

        private Agent<String, R> build() {
            ChatClient client = this.model.get().client().get()
                    .defaultSystem(this.system.get())
                    .defaultAdvisors(new EmptyReplyAdvisor())
                    .build();
            return ChatClientAgent.of(client, this.reply);
        }
    }

    record StageModel(Supplier<ChatClient.Builder> client, TokenEstimator estimator, int usable, int reserved) {
    }

    private static final class ContextExhausted extends RuntimeException {
    }

    /**
     * Keeps a diagnostic for the terminal step or the agent triage named. Exception messages,
     * prompts, replies, and model-supplied names are not logged here.
     */
    private static final class Fallbacks implements NodeInterceptor {

        private final FailureClassifier failures;

        Fallbacks(FailureClassifier failures) {
            this.failures = Objects.requireNonNull(failures, "failures");
        }

        @Override
        public Object aroundNode(Joinpoint jp, Node<Object, Object> node, Object input, ExecutionContext context) {
            try {
                return jp.proceed(node, input, context);
            }
            catch (RuntimeException ex) {
                State state = (State) input;
                String stage = node.getName();
                Diagnostic diagnostic = Diagnostic.of(ex, this.failures);
                log.warn("improvement {}: {} ({})", stage, diagnostic, ex.getClass().getName());
                Triage triage = state.triage();
                String agent = triage == null ? state.replay().fallback() : triage.agent();
                Verdict verdict = triage == null ? Verdict.MISSED : triage.verdict();
                return state.decided(keep(agent, verdict, ChangeKind.INSTRUCTION, diagnostic.message(stage)));
            }
        }
    }

    private enum Diagnostic {
        EMPTY_REPLY, CONTEXT_EXHAUSTED, OUTPUT_TRUNCATED, INVALID_REPLY, STAGE_FAILED;

        static Diagnostic of(RuntimeException error, FailureClassifier failures) {
            Throwable cause = error;
            for (int depth = 0; cause != null && depth < 12; depth++, cause = cause.getCause()) {
                switch (cause) {
                    case EmptyReplyAdvisor.EmptyReply ignored -> { return EMPTY_REPLY; }
                    case ContextExhausted ignored -> { return CONTEXT_EXHAUSTED; }
                    case JacksonException ignored -> { return INVALID_REPLY; }
                    case StepFailureException step -> { return classified(step.failure()); }
                    default -> { }
                }
            }
            return classified(failures.classify(error));
        }

        private static Diagnostic classified(StepFailure failure) {
            if (failure.is(ReasonCode.CONTEXT_BUDGET) || failure.is(ReasonCode.CONTEXT_TRUNCATED)) {
                return CONTEXT_EXHAUSTED;
            }
            if (failure.is(ReasonCode.OUTPUT_TRUNCATED)) {
                return OUTPUT_TRUNCATED;
            }
            return failure.is(ReasonCode.UNPARSEABLE) ? INVALID_REPLY : STAGE_FAILED;
        }

        String message(String stage) {
            return "Improvement " + stage + " [" + name().toLowerCase(java.util.Locale.ROOT).replace('_', '-') + "]: "
                    + switch (this) {
                        case EMPTY_REPLY -> "The model returned no text. Check the stage model or try another model.";
                        case CONTEXT_EXHAUSTED -> "The evidence did not fit the stage model's context. "
                                + "Use a larger context or reduce the prompt and reserved output.";
                        case OUTPUT_TRUNCATED -> "The model stopped at its output limit. "
                                + "Increase the stage output limit or request a smaller change.";
                        case INVALID_REPLY -> "The model did not return valid structured output.";
                        case STAGE_FAILED -> "The stage could not finish. Check the stage model and worker logs.";
                    };
        }
    }

    /** What the pass has come to: its replay, then each agent's answer, until a node decides. */
    record State(ImprovementReplay replay, @Nullable Triage triage, List<Judgment> prior,
            @Nullable Draft draft, @Nullable Review review, @Nullable String rejected, @Nullable Decision decision) {

        static State of(ImprovementReplay replay) {
            return new State(replay, null, List.of(), null, null, null, null);
        }

        boolean decided() {
            return this.decision != null;
        }

        Triage triaged() {
            return Objects.requireNonNull(this.triage, "triage");
        }

        Draft drafted() {
            return Objects.requireNonNull(this.draft, "draft");
        }

        Review reviewed() {
            return Objects.requireNonNull(this.review, "review");
        }

        State withTriage(Triage triage) {
            return new State(this.replay, triage, this.prior, null, null, null, null);
        }

        State withPrior(List<Judgment> prior) {
            return new State(this.replay, this.triage, List.copyOf(prior), null, null, null, null);
        }

        State withDraft(Draft draft) {
            return new State(this.replay, this.triage, this.prior, draft, null, this.rejected, null);
        }

        State withReview(Review review) {
            return new State(this.replay, this.triage, this.prior, this.draft, review, this.rejected,
                    null);
        }

        State withRejection(String rejected) {
            return new State(this.replay, this.triage, this.prior, this.draft, this.review, rejected,
                    null);
        }

        State decided(Decision decision) {
            return new State(this.replay, this.triage, this.prior, this.draft, this.review, this.rejected,
                    decision);
        }
    }

    /** The agent triage named, with the verdict and change kind its codes stand for. */
    record Triage(String agent, Verdict verdict, ChangeKind kind, String suggestion) {

        /** Null when the reply names no agent, or names an improvement agent. */
        static @Nullable Triage of(TriageReply reply) {
            if (reply.agent() == null || reply.agent().isBlank() || new AgentId(reply.agent()).improvement()) {
                return null;
            }
            return new Triage(reply.agent(), verdict(reply.verdict()), kind(reply.changeKind()),
                    text(reply.suggestion(), "Triage gave no suggestion."));
        }

        private static Verdict verdict(@Nullable String code) {
            try {
                return Verdict.parse(code);
            }
            catch (RuntimeException ex) {
                return Verdict.MISSED;
            }
        }

        private static ChangeKind kind(@Nullable String code) {
            try {
                return ChangeKind.parse(code);
            }
            catch (RuntimeException ex) {
                return ChangeKind.INSTRUCTION;
            }
        }
    }

    /** A drafted change, with the files that had both a path and content. */
    record Draft(String suggestion, List<FileEdit> edits) {

        static Draft of(DraftReply reply) {
            List<FileEdit> edits = reply.files() == null ? List.of()
                    : reply.files().stream().filter(file -> file != null && file.path() != null && file.content() != null)
                            .map(file -> new FileEdit(file.path(), file.content())).toList();
            return new Draft(text(reply.suggestion(), "The draft gave no suggestion."), edits);
        }
    }

    record Review(boolean accepted, @Nullable String suggestion) {

        static Review of(ReviewReply reply) {
            return new Review(Boolean.TRUE.equals(reply.accepted()), reply.suggestion());
        }
    }

    /** Triage's reply. The verdict and change kind are read as codes, and an unknown code falls back. */
    record TriageReply(@Nullable String agent, @Nullable String verdict, @Nullable String changeKind,
            @Nullable String suggestion) {
    }

    record DraftReply(@Nullable String suggestion, @Nullable List<FileReply> files) {
    }

    record FileReply(@Nullable String path, @Nullable String content) {
    }

    record ReviewReply(@Nullable Boolean accepted, @Nullable String suggestion) {
    }
}
