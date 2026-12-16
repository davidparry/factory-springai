package com.davidparry.factory.adapter.agent;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;

import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.SmartLifecycle;

import com.davidparry.factory.adapter.llm.GuardedChatClientFactory;
import com.davidparry.factory.adapter.llm.ModelHealth;
import com.davidparry.factory.adapter.llm.ResolvedModel;
import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.domain.agent.Agent;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentObserver;
import com.davidparry.factory.domain.agent.AgentSession;
import com.davidparry.factory.domain.agent.AgentSpec;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.agent.StepFailureException;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.model.ModelProfile;
import com.davidparry.factory.domain.model.PromptUsage;
import com.davidparry.factory.domain.readiness.GoldenCase;
import com.davidparry.factory.domain.readiness.ReadinessVerdict;
import com.davidparry.factory.domain.readiness.RequirementsDocument;
import com.davidparry.factory.observability.AppMeters;

/**
 * Replays the golden readiness cases, and each one that names acceptance criteria renumbered,
 * through readiness on one model at a time, on a board of its own that nothing archives. It checks a
 * model the first time the factory calls it, when the model's profile changes, and when its
 * guardrail refusals spike, and it checks each of readiness's models while the factory is idle.
 * Checks stop for the UTC day once their calls have spent {@link CanarySettings#dailyTokens()}, and a
 * model already cooling down is not checked.
 *
 * <p>A model whose verdict misses a case, or whose reply a guard or the schema refuses, is taken out
 * of routing: the router skips it for every agent, as {@code drifted}, until a later check passes it.
 * A dropped model is checked again once {@link CanarySettings#coolDown()} has passed since its last
 * check, unless it is cooling down, as well as on the triggers above. When every model of an agent
 * is out, that agent's step fails as {@code no-model-available}, so a drifted model judges no run.
 * A call that fails any other way is an {@code error}, which the router already answers for. Each
 * check counts as {@link AppMeters#CANARY} by model and outcome. Its calls are not heard by the
 * factory's observers, but they count against the model's budgets and readiness's, as any call
 * does. The thread starts only with {@code factory.canary.enabled}, because every check spends tokens.
 */
public final class ReadinessCanary implements SmartLifecycle {

    public static final String PASSED = "passed";

    public static final String FAILED = "failed";

    public static final String ERROR = "error";

    public static final String SKIPPED = "skipped";

    static final String FIRST_USE = "first-use";

    static final String PROFILE_CHANGE = "profile-change";

    static final String SPIKE = "spike";

    static final String IDLE = "idle";

    static final String RECHECK = "recheck";

    /** How far a variant moves a case's acceptance criterion ids. */
    static final int VARIANT_OFFSET = 40;

    private static final Logger log = LoggerFactory.getLogger(ReadinessCanary.class);

    private final Supplier<List<ResolvedModel>> models;

    private final Judge judge;

    private final List<GoldenCase> cases;

    private final ModelHealth health;

    private final CanarySignals signals;

    private final MeterRegistry registry;

    private final Clock clock;

    private final CanarySettings settings;

    private final boolean enabled;

    private final Map<String, ModelProfile> checked = new HashMap<>();

    private final Map<String, Instant> lastChecked = new HashMap<>();

    private final AgentObserver tokens = new AgentObserver() {

        @Override
        public void modelTokens(AgentId agent, String model, PromptUsage prompt, long completionTokens) {
            spend(prompt.total() + completionTokens);
        }
    };

    private Instant lastIdle;

    private LocalDate day;

    private long spent;

    private volatile boolean running;

    private Thread thread;

    /** The canary of {@code spec}, readiness, on each model {@code chatClients} gives it, built by {@code factory}. */
    public ReadinessCanary(PackAgentFactory factory, GuardedChatClientFactory chatClients,
            AgentSpec<RequirementsDocument, ReadinessVerdict> spec, List<GoldenCase> golden, ModelHealth health,
            CanarySignals signals, MeterRegistry registry, Clock clock, CanarySettings settings, boolean enabled) {
        this(() -> chatClients.candidates(spec.id(), spec.modelRole(), spec.llm()),
                (model, board, observer) -> factory.canary(spec, model, board, observer), withVariants(golden), health,
                signals, registry, clock, settings, enabled);
    }

    ReadinessCanary(Supplier<List<ResolvedModel>> models, Judge judge, List<GoldenCase> cases, ModelHealth health,
            CanarySignals signals, MeterRegistry registry, Clock clock, CanarySettings settings, boolean enabled) {
        this.models = Objects.requireNonNull(models, "models");
        this.judge = Objects.requireNonNull(judge, "judge");
        this.cases = List.copyOf(cases);
        this.health = Objects.requireNonNull(health, "health");
        this.signals = Objects.requireNonNull(signals, "signals");
        this.registry = Objects.requireNonNull(registry, "registry");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.enabled = enabled;
    }

    /** {@code golden}, then each case that names acceptance criteria with its ids moved. */
    static List<GoldenCase> withVariants(List<GoldenCase> golden) {
        List<GoldenCase> cases = new ArrayList<>(golden);
        for (GoldenCase each : golden) {
            GoldenCase variant = each.renumbered(VARIANT_OFFSET);
            if (!variant.requirements().equals(each.requirements())) {
                cases.add(variant);
            }
        }
        return List.copyOf(cases);
    }

    /** Checks each of readiness's models that has a reason to be checked at {@code now}; returns how many. */
    public synchronized int tick(Instant now) {
        boolean idle = this.signals.idle(now, this.settings.idleAfter())
                && (this.lastIdle == null || !now.isBefore(this.lastIdle.plus(this.settings.idleAfter())));
        if (idle) {
            this.lastIdle = now;
        }
        int checks = 0;
        for (ResolvedModel model : this.models.get()) {
            String trigger = trigger(model, idle, now);
            if (trigger != null) {
                check(model, trigger, now);
                checks++;
            }
        }
        return checks;
    }

    private String trigger(ResolvedModel model, boolean idle, Instant now) {
        ModelProfile seen = this.checked.get(model.model());
        if (seen == null && this.signals.used(model.model())) {
            return FIRST_USE;
        }
        if (seen != null && !seen.equals(model.profile())) {
            return PROFILE_CHANGE;
        }
        if (this.signals.takeSpike(model.model())) {
            return SPIKE;
        }
        if (recheckDue(model, now)) {
            return RECHECK;
        }
        return idle ? IDLE : null;
    }

    /** Whether {@code model} is out of routing, not cooling, and cool-down has passed since its last check. */
    private boolean recheckDue(ResolvedModel model, Instant now) {
        return this.health.dropped(model).filter(dropped -> this.health.cooling(model).isEmpty()
                && !now.isBefore(this.lastChecked.getOrDefault(model.model(), dropped.since())
                        .plus(this.settings.coolDown())))
                .isPresent();
    }

    private void check(ResolvedModel model, String trigger, Instant now) {
        this.checked.put(model.model(), model.profile());
        this.lastChecked.put(model.model(), now);
        String outcome = run(model);
        log.info("Canary check of model '{}' on {}: {}", model.model(), trigger, outcome);
        this.registry.counter(AppMeters.CANARY, "model", model.model(), "outcome", outcome).increment();
    }

    private String run(ResolvedModel model) {
        if (this.health.cooling(model).isPresent()) {
            return SKIPPED;
        }
        for (GoldenCase golden : this.cases) {
            if (spentToday() >= this.settings.dailyTokens()) {
                return SKIPPED;
            }
            String miss;
            try {
                miss = miss(golden, judged(model, golden));
            }
            catch (StepFailureException failed) {
                if (!(failed.failure() instanceof StepFailure.Semantic semantic)) {
                    log.warn("Canary case '{}' on model '{}' failed: {}", golden.name(), model.model(),
                            failed.failure());
                    return ERROR;
                }
                miss = "its reply was refused as " + semantic.reason();
            }
            catch (RuntimeException ex) {
                log.warn("Canary case '{}' on model '{}' failed ({})", golden.name(), model.model(), ex.toString());
                return ERROR;
            }
            if (miss != null) {
                this.health.drop(model, "canary case " + golden.name() + ": " + miss);
                log.warn("Model '{}' is out of routing until a canary check passes it: case '{}', {}", model.model(),
                        golden.name(), miss);
                return FAILED;
            }
        }
        this.health.restore(model);
        return PASSED;
    }

    private ReadinessVerdict judged(ResolvedModel model, GoldenCase golden) {
        MemoryStore board = new InMemoryMemoryStore(this.clock);
        WorkId work = new WorkId("canary-" + golden.name());
        board.append(work, board.head(work), Producer.source("canary"),
                List.of(new NewEntry(MemoryId.REQUIREMENTS, "String", golden.requirements())));
        return this.judge.on(model, board, this.tokens).run(new RequirementsDocument(golden.requirements()),
                new AgentSession(work));
    }

    private static String miss(GoldenCase golden, ReadinessVerdict verdict) {
        return golden.satisfiedBy(verdict) ? null
                : "the verdict was %s citing %s".formatted(verdict.status(), verdict.criteriaChecklist());
    }

    private synchronized void spend(long tokens) {
        spentToday();
        this.spent += tokens;
    }

    /** What the canary's calls spent today, UTC; a new day starts at 0. */
    synchronized long spentToday() {
        LocalDate today = LocalDate.ofInstant(this.clock.instant(), ZoneOffset.UTC);
        if (!today.equals(this.day)) {
            this.day = today;
            this.spent = 0;
        }
        return this.spent;
    }

    @Override
    public void start() {
        if (!this.enabled) {
            return;
        }
        this.running = true;
        this.thread = new Thread(this::loop, "canary");
        this.thread.setDaemon(true);
        this.thread.start();
    }

    @Override
    public void stop() {
        this.running = false;
        if (this.thread != null) {
            this.thread.interrupt();
        }
    }

    @Override
    public boolean isRunning() {
        return this.running;
    }

    @Override
    public boolean isAutoStartup() {
        return this.enabled;
    }

    /** Only {@link #stop} interrupts this thread, and it clears {@code running} first. */
    private void loop() {
        while (this.running) {
            try {
                tick(this.clock.instant());
            }
            catch (RuntimeException ex) {
                log.warn("The canary could not list readiness's models ({})", ex.toString());
            }
            try {
                Thread.sleep(this.settings.poll());
            }
            catch (InterruptedException ex) {
                return;
            }
        }
    }

    /** Builds readiness on {@code model} alone, writing to {@code board} and heard by {@code observer}. */
    @FunctionalInterface
    interface Judge {

        Agent<RequirementsDocument, ReadinessVerdict> on(ResolvedModel model, MemoryStore board,
                AgentObserver observer);
    }
}
