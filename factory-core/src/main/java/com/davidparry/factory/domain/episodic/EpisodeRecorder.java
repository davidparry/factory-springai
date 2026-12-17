package com.davidparry.factory.domain.episodic;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.ToIntFunction;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.StepAttempt;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.memory.BoardView;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.MemoryEntry;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryScope;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.run.ApplicationLocator;
import com.davidparry.factory.domain.run.HumanDecision;
import com.davidparry.factory.domain.run.RecordedAttempt;
import com.davidparry.factory.domain.run.RunBoard;
import com.davidparry.factory.domain.run.RunMemory;
import com.davidparry.factory.domain.run.RunState;
import com.davidparry.factory.domain.run.RunStatus;

/**
 * Records an {@link Episode} for each step of a run that ended: its attempts, how it ended, the board
 * entries that show it, and the lesson a person's note or its newest failure suggests. A step that
 * did not succeed takes the run's end only when the run ended at it. Its scope names the application
 * the run read, never a restricted locator, which the run did not open and which may hold a
 * credential. It learns through
 * {@link RunMemory#finished} alone, which the run's memory job calls off the pass, and a job done
 * twice records nothing new.
 */
public final class EpisodeRecorder implements RunMemory {

    private final EpisodeRepository episodes;

    private final MemoryScope scope;

    private final ToIntFunction<AgentId> contracts;

    /**
     * @param scope the tenant, factory and project this instance records under
     * @param contracts the contract version of each agent's pack
     */
    public EpisodeRecorder(EpisodeRepository episodes, MemoryScope scope, ToIntFunction<AgentId> contracts) {
        this.episodes = Objects.requireNonNull(episodes, "episodes");
        this.scope = Objects.requireNonNull(scope, "scope");
        this.contracts = Objects.requireNonNull(contracts, "contracts");
    }

    @Override
    public void finished(RunBoard board, List<ContextId> contexts, RunStatus status) {
        BoardView view = board.view();
        Optional<MemoryEntry> end = view.entries(MemoryId.RUN_STATUS, RunState.class).stream()
                .filter(entry -> view.decode(entry, RunState.class).status() == status)
                .reduce((older, newer) -> newer);
        if (end.isEmpty()) {
            return;
        }
        Ending ending = new Ending(end.get(), view.decode(end.get(), RunState.class), status, this.scope.withRepository(
                board.application().filter(locator -> !locator.restricted()).map(ApplicationLocator::value)
                        .orElse(null)), contexts);
        List<PersonDecision> decisions = personDecisions(view);
        Map<String, List<RecordedAttempt>> steps = board.attempts().stream()
                .collect(Collectors.groupingBy(recorded -> recorded.attempt().step(), LinkedHashMap::new,
                        Collectors.toList()));
        steps.forEach((step, attempts) -> this.episodes.record(episode(board, new StepKey(step), attempts,
                decisions.stream().filter(decided -> decided.decision().step().equals(step)).toList(), ending)));
    }

    private Episode episode(RunBoard board, StepKey step, List<RecordedAttempt> attempts,
            List<PersonDecision> decisions, Ending ending) {
        AgentId agent = new AgentId(attempts.getLast().attempt().agent());
        List<Long> evidence = new ArrayList<>();
        attempts.forEach(recorded -> evidence.add(recorded.entry().sequence()));
        evidence.addAll(outputs(board.view(), attempts));
        decisions.forEach(decided -> evidence.add(decided.sequence()));
        evidence.add(ending.entry().sequence());
        return new Episode(ending.scope(), agent, this.contracts.applyAsInt(agent), board.work(), step,
                attempts.stream().mapToInt(recorded -> recorded.attempt().number()).min().orElseThrow(),
                attempts.stream().mapToInt(recorded -> recorded.attempt().number()).max().orElseThrow(),
                outcome(board, step, ending), failureClass(attempts), evidence, summary(attempts),
                lesson(decisions, attempts), ending.contexts(), ending.entry().recordedAt());
    }

    /** Succeeded unless a person sent the step back after its success; else the run's end, if it ended here. */
    private static EpisodeOutcome outcome(RunBoard board, StepKey step, Ending ending) {
        if (board.succeeded(step).isPresent()) {
            return EpisodeOutcome.SUCCEEDED;
        }
        return step.value().equals(ending.state().step()) ? EpisodeOutcome.endedAt(ending.status())
                : EpisodeOutcome.UNRESOLVED;
    }

    private static String failureClass(List<RecordedAttempt> attempts) {
        return failures(attempts).map(failed -> failed.failureKind() + ":" + failed.reason()).findFirst().orElse(null);
    }

    /** Each attempt's number and result, then the model the last one ended on. */
    private static String summary(List<RecordedAttempt> attempts) {
        String tries = attempts.stream().map(RecordedAttempt::attempt)
                .map(attempt -> "#" + attempt.number() + " "
                        + (attempt.succeeded() ? "succeeded" : attempt.failureKind() + ":" + attempt.reason()))
                .collect(Collectors.joining(", "));
        String model = attempts.getLast().attempt().model();
        return model == null ? tries : tries + " on " + model;
    }

    /** The newest note a person wrote on the step, or else the newest failure's explanation. */
    private static String lesson(List<PersonDecision> decisions, List<RecordedAttempt> attempts) {
        return decisions.reversed().stream().map(decided -> decided.decision().note())
                .filter(note -> !note.isBlank())
                .findFirst()
                .or(() -> failures(attempts).map(StepAttempt::detail).filter(Objects::nonNull)
                        .filter(detail -> !detail.isBlank()).findFirst())
                .orElse(null);
    }

    /** The failed attempts, newest first. */
    private static Stream<StepAttempt> failures(List<RecordedAttempt> attempts) {
        return attempts.reversed().stream().map(RecordedAttempt::attempt).filter(attempt -> !attempt.succeeded());
    }

    /** The decisions-slice entry each success wrote in the same append as its record, by the same agent. */
    private static List<Long> outputs(BoardView view, List<RecordedAttempt> attempts) {
        List<MemoryEntry> written = view.entries(MemoryId.DECISIONS);
        List<Long> outputs = new ArrayList<>();
        for (RecordedAttempt recorded : attempts) {
            if (recorded.attempt().succeeded()) {
                written.stream()
                        .filter(entry -> entry.sequence() < recorded.entry().sequence()
                                && entry.producer().equals(recorded.entry().producer())
                                && entry.payload().equals(recorded.attempt().output()))
                        .reduce((older, newer) -> newer)
                        .ifPresent(entry -> outputs.add(entry.sequence()));
            }
        }
        return outputs;
    }

    /** Each decision a person made, the first on each request as the run reads them, oldest first. */
    private static List<PersonDecision> personDecisions(BoardView view) {
        Set<String> decided = new HashSet<>();
        List<PersonDecision> decisions = new ArrayList<>();
        for (MemoryEntry entry : view.entries(MemoryId.HUMAN_DECISIONS, HumanDecision.class)) {
            HumanDecision decision = view.decode(entry, HumanDecision.class);
            if (decided.add(decision.request()) && entry.producer().equals(Producer.human())) {
                decisions.add(new PersonDecision(entry.sequence(), decision));
            }
        }
        return decisions;
    }

    /** The run-status entry the run ended at, the state it holds, and what every episode of the run shares. */
    private record Ending(MemoryEntry entry, RunState state, RunStatus status, MemoryScope scope,
            List<ContextId> contexts) {
    }

    private record PersonDecision(long sequence, HumanDecision decision) {
    }
}
