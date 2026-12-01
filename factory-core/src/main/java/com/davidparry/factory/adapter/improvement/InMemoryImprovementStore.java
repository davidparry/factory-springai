package com.davidparry.factory.adapter.improvement;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.improvement.ImprovementStore;
import com.davidparry.factory.domain.improvement.Judgment;
import com.davidparry.factory.domain.improvement.LeasedPass;
import com.davidparry.factory.domain.improvement.PassView;
import com.davidparry.factory.domain.improvement.ReplayTurn;
import com.davidparry.factory.domain.improvement.TurnDraft;
import com.davidparry.factory.domain.improvement.TurnKind;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.RunStatus;

/**
 * The improvement store kept in this process. Two stores built on the same {@link State} see the
 * same passes, which is how a second worker skips a pass the first still holds.
 */
public final class InMemoryImprovementStore implements ImprovementStore {

    private final State state;

    public InMemoryImprovementStore() {
        this(new State());
    }

    /** A store that shares {@code state} with another. */
    public InMemoryImprovementStore(State state) {
        this.state = Objects.requireNonNull(state, "state");
    }

    /** The passes this store keeps, shared with {@link #InMemoryImprovementStore(State)}. */
    public State state() {
        return this.state;
    }

    @Override
    public UUID open(WorkId work, Instant now) {
        Objects.requireNonNull(work, "work");
        Objects.requireNonNull(now, "now");
        synchronized (this.state) {
            UUID id = UUID.randomUUID();
            this.state.passes.put(id, new Pass(id, work, null, "OPEN", now, null, null));
            return id;
        }
    }

    @Override
    public void append(UUID passId, TurnDraft turn) {
        Objects.requireNonNull(turn, "turn");
        synchronized (this.state) {
            Pass pass = require(passId);
            long sequence = pass.turns.size() + 1L;
            pass.turns.add(new ReplayTurn(sequence, turn.agent(), turn.attempt(), turn.parentAgent(), turn.model(),
                    turn.kind(), turn.payload()));
        }
    }

    @Override
    public List<ReplayTurn> turns(UUID passId) {
        synchronized (this.state) {
            Pass pass = this.state.passes.get(passId);
            return pass == null ? List.of() : List.copyOf(pass.turns);
        }
    }

    @Override
    public void finish(UUID passId, RunStatus status, String metrics) {
        Objects.requireNonNull(status, "status");
        synchronized (this.state) {
            Pass pass = require(passId);
            if (!"OPEN".equals(pass.state)) {
                throw new IllegalArgumentException("Pass " + passId + " is " + pass.state + ", not open");
            }
            pass.status = status;
            pass.metrics = metrics;
            pass.state = "PENDING";
            pass.leasedUntil = null;
        }
    }

    @Override
    public void discard(UUID passId) {
        synchronized (this.state) {
            Pass pass = this.state.passes.get(passId);
            if (pass != null && !"JUDGED".equals(pass.state)) {
                this.state.passes.remove(passId);
                this.state.judgments.remove(passId);
            }
        }
    }

    @Override
    public Optional<LeasedPass> lease(Instant now, Duration hold) {
        Objects.requireNonNull(now, "now");
        Objects.requireNonNull(hold, "hold");
        synchronized (this.state) {
            Pass waiting = this.state.passes.values().stream()
                    .filter(pass -> "PENDING".equals(pass.state))
                    .filter(pass -> pass.leasedUntil == null || pass.leasedUntil.isBefore(now))
                    .min(Comparator.comparing(pass -> pass.opened))
                    .orElse(null);
            if (waiting == null) {
                return Optional.empty();
            }
            waiting.leasedUntil = now.plus(hold);
            return Optional.of(new LeasedPass(waiting.id, waiting.work, waiting.status, waiting.metrics));
        }
    }

    @Override
    public void release(UUID passId) {
        synchronized (this.state) {
            Pass pass = this.state.passes.get(passId);
            if (pass != null && "PENDING".equals(pass.state)) {
                pass.leasedUntil = null;
            }
        }
    }

    @Override
    public void saveJudgment(UUID passId, Judgment judgment) {
        Objects.requireNonNull(judgment, "judgment");
        synchronized (this.state) {
            Pass pass = require(passId);
            List<Judgment> saved = this.state.judgments.computeIfAbsent(passId, id -> new ArrayList<>());
            saved.removeIf(existing -> existing.agent().equals(judgment.agent()));
            saved.add(judgment);
            long sequence = pass.turns.size() + 1L;
            pass.turns.add(new ReplayTurn(sequence, judgment.agent(), null, null, null, TurnKind.JUDGMENT,
                    judgment.suggestion()));
        }
    }

    @Override
    public void replaceJudgment(UUID passId, Judgment judgment) {
        Objects.requireNonNull(judgment, "judgment");
        synchronized (this.state) {
            List<Judgment> saved = this.state.judgments.get(passId);
            if (saved == null) {
                return;
            }
            for (int i = 0; i < saved.size(); i++) {
                if (saved.get(i).agent().equals(judgment.agent())) {
                    saved.set(i, judgment);
                    return;
                }
            }
        }
    }

    @Override
    public List<Judgment> judgments(UUID passId) {
        synchronized (this.state) {
            return List.copyOf(this.state.judgments.getOrDefault(passId, List.of()));
        }
    }

    @Override
    public boolean deleteSuggestion(UUID passId, String agent) {
        if (agent == null || agent.isBlank()) {
            throw new IllegalArgumentException("A suggestion needs the agent it judges");
        }
        synchronized (this.state) {
            Pass pass = this.state.passes.get(passId);
            List<Judgment> saved = this.state.judgments.get(passId);
            boolean missing = pass == null || "OPEN".equals(pass.state) || saved == null
                    || !saved.removeIf(item -> item.agent().equals(agent));
            if (missing) {
                return false;
            }
            pass.turns.removeIf(turn -> turn.kind() == TurnKind.JUDGMENT && agent.equals(turn.agent()));
            if (saved.isEmpty()) {
                this.state.judgments.remove(passId);
                pass.turns.clear();
            }
            return true;
        }
    }

    @Override
    public List<Judgment> recent(AgentId agent, int limit) {
        Objects.requireNonNull(agent, "agent");
        if (limit < 1) {
            throw new IllegalArgumentException("A recent-judgment limit starts at 1, not " + limit);
        }
        synchronized (this.state) {
            List<Judgment> found = new ArrayList<>();
            List<Pass> newest = new ArrayList<>(this.state.passes.values());
            newest.sort(Comparator.comparing((Pass pass) -> pass.opened).reversed());
            for (Pass pass : newest) {
                for (Judgment judgment : this.state.judgments.getOrDefault(pass.id, List.of()).reversed()) {
                    if (judgment.agent().equals(agent.value())) {
                        found.add(judgment);
                        if (found.size() == limit) {
                            return List.copyOf(found);
                        }
                    }
                }
            }
            return List.copyOf(found);
        }
    }

    @Override
    public void markJudged(UUID passId) {
        synchronized (this.state) {
            Pass pass = require(passId);
            pass.state = "JUDGED";
            pass.leasedUntil = null;
        }
    }

    @Override
    public List<PassView> list() {
        synchronized (this.state) {
            return this.state.passes.values().stream().map(Pass::view).toList();
        }
    }

    @Override
    public Optional<PassView> get(UUID passId) {
        synchronized (this.state) {
            Pass pass = this.state.passes.get(passId);
            return pass == null ? Optional.empty() : Optional.of(pass.view());
        }
    }

    @Override
    public int sweep(Instant olderThan) {
        Objects.requireNonNull(olderThan, "olderThan");
        synchronized (this.state) {
            List<UUID> drop = this.state.passes.values().stream()
                    .filter(pass -> pass.opened.isBefore(olderThan))
                    .map(pass -> pass.id)
                    .toList();
            drop.forEach(id -> {
                this.state.passes.remove(id);
                this.state.judgments.remove(id);
            });
            return drop.size();
        }
    }

    private Pass require(UUID passId) {
        Pass pass = this.state.passes.get(passId);
        if (pass == null) {
            throw new IllegalArgumentException("No improvement pass " + passId);
        }
        return pass;
    }

    /** The passes one or more stores share. */
    public static final class State {

        private final Map<UUID, Pass> passes = new LinkedHashMap<>();

        private final Map<UUID, List<Judgment>> judgments = new LinkedHashMap<>();
    }

    private static final class Pass {

        private final UUID id;

        private final WorkId work;

        private final Instant opened;

        private RunStatus status;

        private String state;

        private Instant leasedUntil;

        private String metrics;

        private final List<ReplayTurn> turns = new ArrayList<>();

        private Pass(UUID id, WorkId work, RunStatus status, String state, Instant opened, Instant leasedUntil,
                String metrics) {
            this.id = id;
            this.work = work;
            this.status = status;
            this.state = state;
            this.opened = opened;
            this.leasedUntil = leasedUntil;
            this.metrics = metrics;
        }

        private PassView view() {
            return new PassView(this.id, this.work, this.status, this.state, this.opened, this.metrics);
        }
    }
}
