package com.davidparry.factory.adapter.agent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;

import org.jspecify.annotations.Nullable;

import com.davidparry.factory.adapter.llm.CallEstimate;
import com.davidparry.factory.adapter.llm.CostGuard;
import com.davidparry.factory.adapter.llm.ModelRouter;
import com.davidparry.factory.adapter.llm.ResolvedModel;
import com.davidparry.factory.adapter.improvement.Replay;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentObserver;
import com.davidparry.factory.domain.agent.AgentSession;
import com.davidparry.factory.domain.agent.AgentSpec;
import com.davidparry.factory.domain.agent.AttemptContext;
import com.davidparry.factory.domain.agent.ContextPlan;
import com.davidparry.factory.domain.agent.ContextSelection;
import com.davidparry.factory.domain.agent.MemoryPack;
import com.davidparry.factory.domain.agent.ModelRole;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.agent.StepFailureException;
import com.davidparry.factory.domain.model.ContextBudget;

/**
 * Moves one call between an agent's models. They are tried in the {@link ModelRouter}'s order,
 * which its category's strategy sets from what the task would take on each, and a call moves to the
 * next one only when its model is down, rate-limited, refusing the key, missing, disabled, or out
 * of budget, or when a delivery judge still fails evidence validation on its retry.
 * Each model gets a prompt planned for its own window and keeps the whole tool loop;
 * replaying a half-finished loop is safe for the board and memory tools, which only read, but an
 * MCP tool may run again.
 */
final class ModelFailover<O> {

    static final String SERVED = "served";

    private final AgentId agent;

    private final ModelRole role;

    private final List<ModelCandidate> candidates;

    private final AgentRequests<O> requests;

    private final ReplyParser<O> parser;

    private final AgentRuntime runtime;

    /** {@code candidates} are the agent's models in its configured order, the primary first. */
    ModelFailover(AgentSpec<?, O> spec, List<ModelCandidate> candidates, AgentRequests<O> requests,
            ReplyParser<O> parser, AgentRuntime runtime) {
        this.agent = spec.id();
        this.role = spec.modelRole();
        this.candidates = List.copyOf(candidates);
        if (this.candidates.isEmpty()) {
            throw new IllegalArgumentException("Agent '%s' has no model to run on".formatted(this.agent));
        }
        this.requests = Objects.requireNonNull(requests, "requests");
        this.parser = Objects.requireNonNull(parser, "parser");
        this.runtime = Objects.requireNonNull(runtime, "runtime");
    }

    /** The agent's models in the order the router would try them now for {@code taskInput}. */
    List<ModelCandidate> order(String taskInput) {
        if (this.candidates.size() == 1 || this.candidates.stream().anyMatch(candidate -> candidate.model() == null)) {
            return this.candidates;
        }
        Map<CallEstimate, ModelCandidate> byEstimate = new IdentityHashMap<>();
        List<CallEstimate> estimates = new ArrayList<>();
        for (ModelCandidate candidate : this.candidates) {
            CallEstimate estimate = estimate(candidate, taskInput);
            byEstimate.put(estimate, candidate);
            estimates.add(estimate);
        }
        return this.runtime.router().order(this.role, estimates).stream().map(byEstimate::get).toList();
    }

    /** What a call on {@code candidate} would take before memory is added, and whether the task fits it. */
    private static CallEstimate estimate(ModelCandidate candidate, String taskInput) {
        ContextBudget budget = candidate.budget();
        int task = candidate.estimator().estimate(taskInput);
        return new CallEstimate(candidate.model(), (long) budget.fixed() + task, candidate.model().maxTokens(),
                budget.usable(), budget.availableForMemory(task) >= 0);
    }

    /** The answer to {@code taskInput}, from a call whose memory is read from the board at {@code head}. */
    Answer<O> answer(String taskInput, AgentSession session, long head, @Nullable Consumer<O> evidenceCheck) {
        Route route = new Route(session, taskInput, head);
        for (ModelCandidate candidate : route.order) {
            ResolvedModel model = candidate.model();
            if (model != null) {
                Optional<ModelRouter.Skip> unusable = this.runtime.router().unusable(model);
                if (unusable.isPresent()) {
                    route.skipped(candidate, unusable.get());
                    continue;
                }
            }
            MemoryPack pack;
            try {
                pack = route.plan(candidate, taskInput);
            }
            catch (StepFailureException refused) {
                this.runtime.observer().guardrailViolated(this.agent, candidate.modelName(),
                        ReasonCode.CONTEXT_BUDGET);
                if (candidate == this.candidates.getFirst()) {
                    route.report();
                    throw refused;
                }
                route.skipped(candidate, new ModelRouter.Skip(ReasonCode.CONTEXT_BUDGET, refused));
                continue;
            }
            if (model != null && this.runtime.router().overBudget(this.agent, model,
                    (long) candidate.budget().fixed() + pack.plan().estimatedTokens(), model.maxTokens())) {
                route.skipped(candidate, new ModelRouter.Skip(ReasonCode.BUDGET, null));
                continue;
            }
            Optional<O> answered = route.call(candidate, pack, evidenceCheck);
            if (answered.isPresent()) {
                return new Answer<>(answered.get(), candidate.modelName());
            }
        }
        throw route.exhausted();
    }

    /** The parsed reply, and the model that gave it, as the observer names models. */
    record Answer<O>(O output, String model) {
    }

    private record Tried(RuntimeException error, StepFailure failure) {
    }

    /**
     * One attempt's way through the agent's models: what each did, the usage of every call, and the
     * memory selection carried from one model's plan to the next.
     */
    private final class Route {

        private final AgentSession session;

        private final long head;

        private final List<ModelCandidate> order;

        private final Map<ModelCandidate, String> cooling = new IdentityHashMap<>();

        /** Models the router moved back for being near a budget. */
        private final Set<ModelCandidate> nearBudget = Collections.newSetFromMap(new IdentityHashMap<>());

        private final Map<ModelCandidate, String> outcomes = new IdentityHashMap<>();

        private final List<Tried> tried = new ArrayList<>();

        private RuntimeException disabled;

        private boolean overBudget;

        /** The model whose call ended the attempt: it answered, or failed in a way the step handles. */
        private ModelCandidate ended;

        private long promptTokens;

        private long completionTokens;

        private int modelCalls;

        private int repairs;

        private long costMicros;

        private ContextSelection prior;

        private String priorFingerprint;

        Route(AgentSession session, String taskInput, long head) {
            this.session = session;
            this.head = head;
            this.order = order(taskInput);
            if (session.attempt() != null) {
                this.prior = session.attempt().priorSelection();
                this.priorFingerprint = session.attempt().priorFingerprint();
            }
            ModelRouter router = ModelFailover.this.runtime.router();
            for (ModelCandidate candidate : ModelFailover.this.candidates) {
                if (candidate.model() == null) {
                    continue;
                }
                Optional<String> coolingReason = router.coolingReason(candidate.model());
                if (coolingReason.isPresent()) {
                    this.cooling.put(candidate, coolingReason.get());
                }
                else if (router.nearBudget(candidate.model())) {
                    this.nearBudget.add(candidate);
                }
            }
        }

        /** The next model plans against what the previous one chose, so a retry keeps its context. */
        MemoryPack plan(ModelCandidate candidate, String taskInput) {
            MemoryPack pack = ModelFailover.this.requests.plan(candidate, taskInput, this.session, this.head,
                    this.prior, this.priorFingerprint);
            if (pack.plan().selection() != null) {
                this.prior = pack.plan().selection();
                this.priorFingerprint = pack.plan().fingerprint();
            }
            return pack;
        }

        void skipped(ModelCandidate candidate, ModelRouter.Skip skip) {
            this.outcomes.put(candidate, skip.reason().code());
            if (skip.reason() == ReasonCode.DISABLED && this.disabled == null) {
                this.disabled = skip.cause();
            }
            this.overBudget |= skip.reason() == ReasonCode.BUDGET;
            routed(candidate, "skipped-" + skip.reason().code());
        }

        Optional<O> call(ModelCandidate candidate, MemoryPack pack, @Nullable Consumer<O> evidenceCheck) {
            ContextPlan plan = pack.plan();
            Replay.context(candidate.modelName(), plan.included(), plan.omitted());
            AgentRuntime runtime = ModelFailover.this.runtime;
            AgentId agent = ModelFailover.this.agent;
            AttemptContext attempt = this.session.attempt();
            ResolvedModel model = candidate.model();
            runtime.observer().contextPlanned(agent, candidate.modelName(),
                    candidate.budget().fixed() + plan.estimatedTokens(), plan.outcome().code());
            if (attempt != null) {
                attempt.report().context(plan.selection(), plan.fingerprint());
                runtime.composer().record(attempt.report(), pack);
            }
            CostGuard costs = model == null ? CostGuard.none() : runtime.router().costGuard(agent, model);
            CallTrace trace = new CallTrace(agent, candidate.modelName(), candidate.estimator(),
                    candidate.budget().promptCeiling(),
                    this.session.budget().spend(this.promptTokens + this.completionTokens), costs,
                    runtime.settings(), runtime.observer());
            boolean checkingEvidence = false;
            try {
                O parsed = runtime.observer().observeCall(agent, candidate.modelName(),
                        () -> ModelFailover.this.parser.parse(ModelFailover.this.requests.send(candidate,
                                plan.userMessage(), this.session, trace), trace));
                if (evidenceCheck != null) {
                    checkingEvidence = true;
                    evidenceCheck.accept(parsed);
                    checkingEvidence = false;
                }
                if (model != null) {
                    spent(model, trace);
                    runtime.router().served(model, trace.rateLimit());
                }
                answeredBy(candidate);
                runtime.composer().shown(plan.included());
                return Optional.of(parsed);
            }
            catch (RuntimeException error) {
                if (model == null) {
                    this.ended = candidate;
                    throw error;
                }
                spent(model, trace);
                StepFailure failure = runtime.router().failed(model, error);
                boolean rejectedEvidence = checkingEvidence && failure.is(ReasonCode.SCHEMA_INVALID);
                if (rejectedEvidence) {
                    this.ended = candidate;
                    runtime.observer().guardrailViolated(agent, candidate.modelName(), ReasonCode.SCHEMA_INVALID);
                }
                this.outcomes.put(candidate, failure.reason());
                routed(candidate, "failed-" + failure.reason());
                // First let the step retry the same judge with the actual missing evidence. If it
                // still can't supply valid citations, try another configured judge on the same candidate.
                if (!ModelRouter.fallsBack(failure)
                        && !(rejectedEvidence && attempt != null && attempt.number() > 1)) {
                    this.ended = candidate;
                    throw error;
                }
                this.tried.add(new Tried(error, failure));
                return Optional.empty();
            }
            finally {
                this.promptTokens += trace.promptTokens();
                this.completionTokens += trace.completionTokens();
                this.modelCalls += trace.modelCalls();
                this.repairs += trace.repairs();
                report();
            }
        }

        /** The router's ledger and the observer get the call's tokens, and the attempt and the observer its cost. */
        private void spent(ResolvedModel model, CallTrace trace) {
            long cost = ModelFailover.this.runtime.router().spent(ModelFailover.this.agent, model, trace.prompt(),
                    trace.completionTokens());
            this.costMicros += cost;
            AgentObserver observer = ModelFailover.this.runtime.observer();
            observer.modelTokens(ModelFailover.this.agent, model.model(), trace.prompt(), trace.completionTokens());
            if (model.profile().priced()) {
                observer.modelSpent(ModelFailover.this.agent, model.model(), cost / 1_000_000.0);
            }
        }

        /** The cooling and near-budget models after the one that answered were passed over, and say so. */
        private void answeredBy(ModelCandidate candidate) {
            this.ended = candidate;
            this.outcomes.put(candidate, SERVED);
            routed(candidate, SERVED);
            for (ModelCandidate later : this.order.subList(this.order.indexOf(candidate) + 1, this.order.size())) {
                if (this.cooling.containsKey(later)) {
                    passedOver(later, ReasonCode.COOLING);
                }
                else if (this.nearBudget.contains(later)) {
                    passedOver(later, ReasonCode.NEAR_BUDGET);
                }
            }
        }

        private void passedOver(ModelCandidate candidate, ReasonCode reason) {
            this.outcomes.put(candidate, reason.code());
            routed(candidate, "skipped-" + reason.code());
        }

        private void routed(ModelCandidate candidate, String outcome) {
            if (candidate.model() != null) {
                ModelFailover.this.runtime.observer().modelRouted(ModelFailover.this.agent, candidate.model().model(),
                        outcome);
            }
        }

        /**
         * What each model did, in the agent's order, such as {@code claude-sonnet-5-5:rate-limited},
         * {@code qwen3:4b-thinking-2507-q4_K_M:served}.
         */
        private List<String> routing() {
            List<String> routing = new ArrayList<>();
            for (ModelCandidate candidate : ModelFailover.this.candidates) {
                String outcome = this.outcomes.get(candidate);
                if (outcome != null) {
                    routing.add(candidate.modelName() + ":" + outcome);
                }
            }
            return routing;
        }

        void report() {
            AttemptContext attempt = this.session.attempt();
            if (attempt != null) {
                attempt.report().usage(this.promptTokens, this.completionTokens, this.modelCalls, this.repairs,
                        this.costMicros);
                attempt.report().routing(this.ended == null ? null : this.ended.modelName(), routing());
            }
        }

        /**
         * Nothing answered. One model that failed alone fails as it did; a disabled model alone keeps
         * its refusal; otherwise the step sees {@link ReasonCode#NO_MODEL}, transient when waiting
         * could help.
         */
        RuntimeException exhausted() {
            report();
            String detail = "no model could take the call: " + String.join(", ", routing());
            if (this.tried.isEmpty()) {
                if (this.disabled != null
                        && this.outcomes.values().stream().allMatch(ReasonCode.DISABLED.code()::equals)) {
                    return this.disabled;
                }
                return new StepFailureException(this.overBudget
                        ? new StepFailure.Transient(ReasonCode.NO_MODEL, detail)
                        : new StepFailure.Fatal(ReasonCode.NO_MODEL, detail));
            }
            if (this.tried.size() == 1 && this.outcomes.size() == 1) {
                return this.tried.getFirst().error();
            }
            if (this.tried.stream().anyMatch(failed -> failed.failure() instanceof StepFailure.Transient)
                    || this.overBudget) {
                return new StepFailureException(new StepFailure.Transient(ReasonCode.NO_MODEL, detail));
            }
            return new StepFailureException(this.tried.getFirst().failure());
        }
    }
}
