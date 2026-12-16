package com.davidparry.factory.adapter.graph;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.LockSupport;

import org.junit.jupiter.api.Test;
import org.springframework.ai.agent.AgentListener;
import org.springframework.ai.agent.AgentRunResult;
import org.springframework.ai.agent.AttributeKey;
import org.springframework.ai.agent.ExecutionContext;
import org.springframework.ai.agent.ExecutionContextPropagation;
import org.springframework.ai.agent.InteractionRequiredException;
import org.springframework.ai.agent.RunEvent;
import org.springframework.ai.agent.RunException;
import org.springframework.ai.agent.RunHook;
import org.springframework.ai.agent.RunIdentification;
import org.springframework.ai.agent.chatclient.ChatClientAgent;
import org.springframework.ai.agent.checkpoint.CheckpointFeature;
import org.springframework.ai.agent.graph.GraphAgent;
import org.springframework.ai.agent.graph.GraphWalker;
import org.springframework.ai.agent.graph.NodeEvent;
import org.springframework.ai.agent.graph.NodeInterceptor;
import org.springframework.ai.agent.graph.builtins.AgentNodes;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.graph.Graph;
import org.springframework.ai.graph.Node;

import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.testsupport.ScriptedChatModel;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * What the factory's graph engine counts on from Spring AI Agent 0.8.0, which is experimental: how a
 * run interrupts and resumes from the board's checkpoints, how hooks, interceptors and listeners are
 * ordered, and what a subagent sees. A release that changes one of these fails here first.
 */
class SpringAiAgentBehaviourTest {

    private static final RunIdentification RUN = new RunIdentification("work-1", "work-1");

    private static final Work WORK = new Work("work-1");

    private final BoardCheckpointStore checkpoints = new BoardCheckpointStore(
            new InMemoryMemoryStore(Clock.fixed(Instant.parse("2026-12-03T12:00:00Z"), ZoneOffset.UTC)));

    private final List<String> calls = new CopyOnWriteArrayList<>();

    @Test
    void anInterruptedRunResumesOnARebuiltAgentAfterTheLastNodeThatCompleted() {
        AtomicInteger firsts = new AtomicInteger();

        assertThatExceptionOfType(InteractionRequiredException.class)
                .isThrownBy(() -> asking(firsts).result(WORK, RUN))
                .satisfies(interruption -> {
                    assertThat(interruption.getPayload()).isEqualTo("Which regions? (work-1)");
                    assertThat(interruption.getRunId()).isEqualTo(RUN);
                    assertThat(interruption.getPath()).isEqualTo("ask");
                });
        assertThat(this.checkpoints.getLatestSnapshot(RUN).getName()).isEqualTo("first");

        AgentRunResult<String> resumed = asking(firsts).resumeResult(RUN, "EU only");

        assertThat(resumed.output()).isEqualTo("work-1: EU only");
        assertThat(firsts).hasValue(1);
        assertThat(this.calls).as("the root input of a resumed run").containsExactly("null");
        assertThat(this.checkpoints.getLatestSnapshot(RUN)).as("deleted once the run completes").isNull();
    }

    @Test
    void aRunStartedAgainWhileItWaitsIsInterruptedAgainAtTheSameNode() {
        AtomicInteger firsts = new AtomicInteger();
        assertThatExceptionOfType(InteractionRequiredException.class).isThrownBy(() -> asking(firsts).result(WORK, RUN));

        assertThatExceptionOfType(InteractionRequiredException.class).isThrownBy(() -> asking(firsts).result(WORK, RUN))
                .satisfies(interruption -> assertThat(interruption.getPayload()).isEqualTo("Which regions? (work-1)"));
        assertThat(firsts).hasValue(1);
    }

    @Test
    void anInterruptionAtTheFirstNodeLeavesNothingToResumeFrom() {
        GraphAgent<Work, String> agent = GraphAgent
                .builder(Graph.sequence(AgentNodes.interrupt("ask", Work.class, String.class, Work::id)).build())
                .enable(new CheckpointFeature(this.checkpoints))
                .build();
        assertThatExceptionOfType(InteractionRequiredException.class).isThrownBy(() -> agent.result(WORK, RUN));

        assertThatExceptionOfType(RunException.class).isThrownBy(() -> agent.resumeResult(RUN, "EU only"))
                .havingCause()
                .isInstanceOf(IllegalStateException.class)
                .withMessageContaining("has nothing to resume");
    }

    @Test
    void aRunStartedAgainAfterAFailureResumesAfterTheLastNodeThatCompleted() {
        AtomicInteger firsts = new AtomicInteger();
        AtomicInteger seconds = new AtomicInteger();
        Node<Work, Work> flaky = AgentNodes.builder("second").inputType(Work.class).outputType(Work.class)
                .action((work, context) -> {
                    if (seconds.incrementAndGet() == 1) {
                        throw new IllegalStateException("provider down");
                    }
                    return work;
                })
                .build();
        GraphAgent<Work, Work> agent = GraphAgent.builder(Graph.sequence(counting("first", firsts)).then(flaky).build())
                .enable(new CheckpointFeature(this.checkpoints))
                .build();
        assertThatExceptionOfType(RunException.class).isThrownBy(() -> agent.result(WORK, RUN));
        assertThat(this.checkpoints.getLatestSnapshot(RUN).getName()).isEqualTo("first");

        assertThat(agent.result(WORK, RUN).output()).isEqualTo(WORK);
        assertThat(firsts).hasValue(1);
        assertThat(seconds).hasValue(2);
    }

    @Test
    void aResumeValueNoNodeTakesIsLeftForTheNextInterruption() {
        AtomicBoolean paused = new AtomicBoolean();
        NodeInterceptor pausesSecondOnce = (jp, node, input, context) -> {
            if (node.getName().equals("second") && paused.compareAndSet(false, true)) {
                throw new InteractionRequiredException("Approve?", context.getRunId(), node.getName());
            }
            return jp.proceed(node, input, context);
        };
        Graph<Work, String> graph = Graph.sequence(counting("first", new AtomicInteger()))
                .then(counting("second", new AtomicInteger()))
                .then(AgentNodes.interrupt("ask", Work.class, String.class, Work::id))
                .then(finish())
                .build();
        GraphAgent<Work, String> agent = GraphAgent.builder(graph)
                .enable(new CheckpointFeature(this.checkpoints))
                .interceptor(pausesSecondOnce)
                .build();
        assertThatExceptionOfType(InteractionRequiredException.class).isThrownBy(() -> agent.result(WORK, RUN))
                .satisfies(interruption -> assertThat(interruption.getPayload()).isEqualTo("Approve?"));

        assertThat(agent.resumeResult(RUN, "approved").output())
                .as("the interrupt node took the value meant for the interceptor").isEqualTo("work-1: approved");
    }

    /**
     * A resumed walk tests the edges out of the checkpointed node again, so a route that changed while
     * the run waited takes it past the interrupt. That is why the factory enters each wait over a fixed
     * edge from the node that prepares it.
     */
    @Test
    void aResumedRunTestsTheEdgesOutOfItsCheckpointedNodeAgain() {
        AtomicBoolean answered = new AtomicBoolean();
        assertThatExceptionOfType(InteractionRequiredException.class)
                .isThrownBy(() -> routedWait(answered).result("work-1", RUN));

        answered.set(true);
        AgentRunResult<String> resumed = routedWait(answered).resumeResult(RUN, new Reply(true, "EU only"));

        assertThat(resumed.output()).as("the walk went past the interrupt, and nothing took the reply")
                .isEqualTo("work-1: work-1");
    }

    @Test
    void anInterruptEnteredOverAFixedEdgeTakesTheResumeValueAndItsEdgesRouteAndMapIt() {
        AtomicInteger prepared = new AtomicInteger();
        assertThatExceptionOfType(InteractionRequiredException.class)
                .isThrownBy(() -> review(prepared).result("work-1", RUN))
                .satisfies(interruption -> assertThat(interruption.getPayload()).isEqualTo("Approve work-1?"));

        assertThatExceptionOfType(InteractionRequiredException.class)
                .isThrownBy(() -> review(prepared).resumeResult(RUN, new Reply(false, "work-1 in the EU")))
                .satisfies(interruption -> assertThat(interruption.getPayload()).isEqualTo("Approve work-1 in the EU?"));
        AgentRunResult<String> approved = review(prepared).resumeResult(RUN, new Reply(true, "ship it"));

        assertThat(approved.output()).isEqualTo("work-1: ship it");
        assertThat(prepared).as("at the start and when sent back, never on a resume").hasValue(2);
        assertThat(this.calls).containsExactly("prepare work-1", "prepare work-1 in the EU", "null");
    }

    @Test
    void eachProceedOfANodeInterceptorCountsAgainstTheRunsIterationBudget() {
        AtomicInteger runs = new AtomicInteger();
        List<String> events = new CopyOnWriteArrayList<>();
        NodeInterceptor thrice = (jp, node, input, context) -> {
            jp.proceed(node, input, context);
            jp.proceed(node, input, context);
            return jp.proceed(node, input, context);
        };
        Graph<Work, Work> graph = Graph.sequence(counting("step", runs)).build();

        GraphAgent.builder(graph)
                .interceptor(thrice)
                .attribute(GraphWalker.MAX_ITERATIONS, context -> 3)
                .listener(AgentListener.of(NodeEvent.class, event -> events.add(event.getClass().getSimpleName())))
                .build()
                .result(WORK);

        assertThat(runs).hasValue(3);
        assertThat(events).containsExactly("NodeStartedEvent", "NodeCompletedEvent");
        GraphAgent<Work, Work> tight = GraphAgent.builder(graph)
                .interceptor(thrice)
                .attribute(GraphWalker.MAX_ITERATIONS, context -> 2)
                .build();
        assertThatExceptionOfType(RunException.class).isThrownBy(() -> tight.result(WORK))
                .havingCause()
                .isInstanceOf(IllegalStateException.class)
                .withMessage("Graph exceeded max iteration: 2");
        assertThat(runs).hasValue(5);
    }

    @Test
    void anIsolatedSubagentSeesOnlyItsInputAndLeavesTheParentsConversationAlone() {
        ScriptedChatModel model = ScriptedChatModel.scripted().respondsWith("triaged");

        AgentRunResult<String> result = noted(model, ExecutionContextPropagation.ISOLATED).result("Triage this pass");

        assertThat(result.output()).isEqualTo("triaged");
        assertThat(model.lastPrompt().getInstructions()).extracting(Message::getText)
                .containsExactly("Triage this pass");
        assertThat(result.messages()).extracting(Message::getText).containsExactly("The parent's note");
    }

    @Test
    void aDelegatedSubagentSeesTheParentsConversationAndAddsItsExchangeToIt() {
        ScriptedChatModel model = ScriptedChatModel.scripted().respondsWith("triaged");

        AgentRunResult<String> result = noted(model, ExecutionContextPropagation.DELEGATED).result("Triage this pass");

        assertThat(model.lastPrompt().getInstructions()).extracting(Message::getText)
                .containsExactly("The parent's note", "Triage this pass");
        assertThat(result.messages()).extracting(Message::getText)
                .containsExactly("The parent's note", "Triage this pass", "triaged");
    }

    @Test
    void runHooksStartInTheOrderTheyWereInstalledAndEndInTheSameOrder() {
        hooked(counting("only", new AtomicInteger())).result(WORK);
        assertThat(this.calls).containsExactly("a start", "b start", "a completed", "b completed");

        this.calls.clear();
        assertThatExceptionOfType(RunException.class).isThrownBy(() -> hooked(failing("only")).result(WORK));
        assertThat(this.calls).containsExactly("a start", "b start", "a failed", "b failed");

        this.calls.clear();
        assertThatExceptionOfType(InteractionRequiredException.class)
                .isThrownBy(() -> hooked(AgentNodes.interrupt("ask", Work.class, String.class, Work::id)).result(WORK));
        assertThat(this.calls).containsExactly("a start", "b start", "a interrupted", "b interrupted");
    }

    @Test
    void aHookThatThrowsAtStartFailsTheRunAndOnlyTheHooksBeforeItHearOfIt() {
        RunHook refusing = new RunHook() {

            @Override
            public void onRunStart(ExecutionContext context) {
                SpringAiAgentBehaviourTest.this.calls.add("b start");
                throw new IllegalStateException("kill switch");
            }

            @Override
            public void onRunFailure(RunException error, ExecutionContext context) {
                SpringAiAgentBehaviourTest.this.calls.add("b failed");
            }
        };
        AtomicInteger runs = new AtomicInteger();
        GraphAgent<Work, Work> agent = GraphAgent.builder(Graph.sequence(counting("only", runs)).build())
                .hook(recording("a"))
                .hook(refusing)
                .hook(recording("c"))
                .build();

        assertThatExceptionOfType(RunException.class).isThrownBy(() -> agent.result(WORK))
                .havingCause()
                .withMessage("kill switch");
        assertThat(this.calls).containsExactly("a start", "b start", "a failed");
        assertThat(runs).hasValue(0);
    }

    @Test
    void aRunHookStartsBeforeTheRunHasItsInputAndAttributes() {
        AttributeKey<String> owner = AttributeKey.of("owner", String.class);
        List<String> seen = new ArrayList<>();
        RunHook peeking = new RunHook() {

            @Override
            public void onRunStart(ExecutionContext context) {
                seen.add(context.getInputValue() + " " + context.getAttribute(owner));
            }

            @Override
            public void onRunCompletion(Object output, ExecutionContext context) {
                seen.add(context.getInputValue() + " " + context.getAttribute(owner));
            }
        };

        GraphAgent.builder(Graph.sequence(counting("only", new AtomicInteger())).build())
                .attribute(owner, context -> "team-a")
                .hook(peeking)
                .build()
                .result(WORK);

        assertThat(seen).containsExactly("null null", "Work[id=work-1] team-a");
    }

    @Test
    void theLastInstalledInterceptorIsTheOutermost() {
        GraphAgent.builder(Graph.sequence(counting("only", new AtomicInteger())).build())
                .interceptor(around("first installed"))
                .interceptor(around("last installed"))
                .build()
                .result(WORK);

        assertThat(this.calls).containsExactly("last installed in", "first installed in", "first installed out",
                "last installed out");
    }

    @Test
    void listenersHaveHeardHowTheRunEndedBeforeItsCallerHears() {
        AgentListener<RunEvent> slow = AgentListener.of(RunEvent.class, event -> {
            LockSupport.parkNanos(Duration.ofMillis(20).toNanos());
            this.calls.add(event.getClass().getSimpleName());
        });

        GraphAgent.builder(Graph.sequence(counting("only", new AtomicInteger())).build()).listener(slow).build()
                .result(WORK);
        assertThat(this.calls).containsExactly("RunStartedEvent", "RunCompletedEvent");

        this.calls.clear();
        GraphAgent<Work, Work> failing = GraphAgent.builder(Graph.sequence(failing("only")).build()).listener(slow)
                .build();
        assertThatExceptionOfType(RunException.class).isThrownBy(() -> failing.result(WORK));
        assertThat(this.calls).containsExactly("RunStartedEvent", "RunFailedEvent");
    }

    @Test
    void aFailureReachesTheCallerAsARunExceptionOfTheRunAndOneOfTheRunIsNotWrappedAgain() {
        IllegalStateException broken = new IllegalStateException("broken");
        RunException ofTheRun = new RunException(RUN, broken);

        assertThatExceptionOfType(RunException.class)
                .isThrownBy(() -> GraphAgent.builder(Graph.sequence(throwing("only", broken)).build()).build()
                        .result(WORK, RUN))
                .satisfies(error -> {
                    assertThat(error.getRunId()).isEqualTo(RUN);
                    assertThat(error.getCause()).isSameAs(broken);
                });
        assertThatExceptionOfType(RunException.class)
                .isThrownBy(() -> GraphAgent.builder(Graph.sequence(throwing("only", ofTheRun)).build()).build()
                        .result(WORK, RUN))
                .isSameAs(ofTheRun);
    }

    private GraphAgent<Work, String> asking(AtomicInteger firsts) {
        Graph<Work, String> graph = Graph.sequence(counting("first", firsts))
                .then(AgentNodes.interrupt("ask", Work.class, String.class, work -> "Which regions? (" + work.id() + ")"))
                .then(finish())
                .build();
        return GraphAgent.builder(graph).enable(new CheckpointFeature(this.checkpoints)).build();
    }

    /** Prepares a wait the run enters only while nobody has answered, and finishes once somebody has. */
    private GraphAgent<String, String> routedWait(AtomicBoolean answered) {
        Node<String, String> prepare = preparing(new AtomicInteger());
        Node<String, Reply> wait = AgentNodes.interrupt("wait", String.class, Reply.class, work -> "Approve " + work + "?");
        Node<String, String> finish = finish();
        Graph<String, String> graph = Graph.builder().inputType(String.class).outputType(String.class).build(steps -> {
            steps.edge(steps.start, prepare);
            steps.conditionalEdge(prepare, wait, work -> !answered.get());
            steps.conditionalEdge(prepare, finish, work -> answered.get());
            steps.transformingEdge(wait, finish, Reply::note);
            steps.edge(finish, steps.end);
        });
        return GraphAgent.builder(graph).enable(new CheckpointFeature(this.checkpoints)).build();
    }

    /** A wait entered over a fixed edge, whose reply finishes the run or sends its note back to be prepared again. */
    private GraphAgent<String, String> review(AtomicInteger prepared) {
        Node<String, String> prepare = preparing(prepared);
        Node<String, Reply> wait = AgentNodes.interrupt("wait", String.class, Reply.class, work -> "Approve " + work + "?");
        Node<String, String> finish = finish();
        Graph<String, String> graph = Graph.builder().inputType(String.class).outputType(String.class).build(steps -> {
            steps.edge(steps.start, prepare);
            steps.edge(prepare, wait);
            steps.edge(wait, finish, Reply::approved, Reply::note);
            steps.edge(wait, prepare, reply -> !reply.approved(), Reply::note);
            steps.edge(finish, steps.end);
        });
        return GraphAgent.builder(graph).enable(new CheckpointFeature(this.checkpoints)).build();
    }

    private Node<String, String> preparing(AtomicInteger prepared) {
        return AgentNodes.builder("prepare").inputType(String.class).outputType(String.class)
                .action((work, context) -> {
                    prepared.incrementAndGet();
                    this.calls.add("prepare " + work);
                    return work;
                })
                .build();
    }

    private Node<String, String> finish() {
        return AgentNodes.builder("finish").inputType(String.class).outputType(String.class)
                .action((answer, context) -> {
                    this.calls.add(String.valueOf(context.getInputValue()));
                    return context.getRunId().runId() + ": " + answer;
                })
                .build();
    }

    private static GraphAgent<String, String> noted(ScriptedChatModel model, ExecutionContextPropagation propagation) {
        Graph<String, String> graph = Graph
                .sequence(AgentNodes.contributeMessage("note", String.class, text -> new UserMessage("The parent's note")))
                .then(AgentNodes.subAgent("triage", ChatClientAgent.of(ChatClient.create(model)), propagation))
                .build();
        return GraphAgent.builder(graph).build();
    }

    private <O> GraphAgent<Work, O> hooked(Node<Work, O> node) {
        return GraphAgent.builder(Graph.sequence(node).build()).hook(recording("a")).hook(recording("b")).build();
    }

    private RunHook recording(String name) {
        return new RunHook() {

            @Override
            public void onRunStart(ExecutionContext context) {
                SpringAiAgentBehaviourTest.this.calls.add(name + " start");
            }

            @Override
            public void onRunCompletion(Object output, ExecutionContext context) {
                SpringAiAgentBehaviourTest.this.calls.add(name + " completed");
            }

            @Override
            public void onRunFailure(RunException error, ExecutionContext context) {
                SpringAiAgentBehaviourTest.this.calls.add(name + " failed");
            }

            @Override
            public void onRunInterruption(InteractionRequiredException interruption, ExecutionContext context) {
                SpringAiAgentBehaviourTest.this.calls.add(name + " interrupted");
            }
        };
    }

    private NodeInterceptor around(String name) {
        return (jp, node, input, context) -> {
            this.calls.add(name + " in");
            Object output = jp.proceed(node, input, context);
            this.calls.add(name + " out");
            return output;
        };
    }

    private static Node<Work, Work> counting(String name, AtomicInteger runs) {
        return AgentNodes.builder(name).inputType(Work.class).outputType(Work.class).action((work, context) -> {
            runs.incrementAndGet();
            return work;
        }).build();
    }

    private static Node<Work, Work> failing(String name) {
        return throwing(name, new IllegalStateException("broken"));
    }

    private static Node<Work, Work> throwing(String name, RuntimeException error) {
        return AgentNodes.builder(name).inputType(Work.class).outputType(Work.class).action((work, context) -> {
            throw error;
        }).build();
    }

    record Work(String id) {
    }

    record Reply(boolean approved, String note) {
    }
}
