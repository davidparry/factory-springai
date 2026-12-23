package com.davidparry.factory.adapter.graph;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;

import org.springframework.ai.agent.graph.builtins.AgentNodes;
import org.springframework.ai.graph.Graph;
import org.springframework.ai.graph.Node;

/**
 * The graph a run's pass walks. It has a step node for each agent, from {@code architecture.survey}
 * to {@code architecture.delivery-review}, and nodes that wait for answers, wait for a person, handle a run
 * running out of clarification, design review or review rounds, escalate, and complete the run. The
 * design review's and the review's rounds are moves back to an earlier step node, which
 * {@link FactoryRoute} reads from the board like any other. The start, each step node,
 * {@code rounds-exhausted} and each wait have an edge to every one of those nodes, and
 * {@link FactoryRoute}, after the {@link com.davidparry.factory.domain.run.HumanGate}, picks the one
 * the board calls for, so a pass resumed after any node goes where the board says. The first edge out
 * of a node reads the board, and the others test that route.
 *
 * <p>A wait is an {@link AgentNodes#interrupt} node entered from a node that prepares it,
 * {@code ask-answers} or {@code ask-person}, over an edge with no condition. That edge is what takes
 * a run resumed at the preparing node's checkpoint into the wait, where the person's
 * {@link HumanReply} resumes it, rather than past it to wherever the board now routes; and the
 * preparing node leaves a checkpoint to resume at, even when the wait is the first node a pass
 * reaches. Every other node's input and output is the work's id, and the edges out of a wait map the
 * reply back to it.
 */
final class FactoryGraph {

    static final String ASK_ANSWERS = "ask-answers";

    static final String ASK_PERSON = "ask-person";

    /** The nodes whose checkpoint a run waiting for a person, or for answers, resumes at. */
    static final Set<String> PREPARING = Set.of(ASK_ANSWERS, ASK_PERSON);

    private FactoryGraph() {
    }

    static Graph<String, String> of(RunPass pass) {
        String work = pass.board().work().value();
        Map<String, Node<String, String>> nodes = new LinkedHashMap<>();
        FactoryRoute.STEPS.forEach(step -> nodes.put(step, node(step, pass::step)));
        Node<String, String> askAnswers = node(ASK_ANSWERS, pass::askAnswers);
        Node<String, String> askPerson = node(ASK_PERSON, pass::askPerson);
        nodes.put(FactoryRoute.AWAIT_ANSWERS, askAnswers);
        nodes.put(FactoryRoute.AWAIT_PERSON, askPerson);
        nodes.put(FactoryRoute.ROUNDS_EXHAUSTED, node(FactoryRoute.ROUNDS_EXHAUSTED, pass::roundsExhausted));
        nodes.put(FactoryRoute.ESCALATE, node(FactoryRoute.ESCALATE, pass::escalate));
        nodes.put(FactoryRoute.COMPLETE, node(FactoryRoute.COMPLETE, pass::complete));
        Node<String, HumanReply> awaitAnswers = AgentNodes.interrupt(FactoryRoute.AWAIT_ANSWERS, String.class,
                HumanReply.class, pass::waitingForAnswers);
        Node<String, HumanReply> awaitPerson = AgentNodes.interrupt(FactoryRoute.AWAIT_PERSON, String.class,
                HumanReply.class, pass::waitingForPerson);
        return Graph.builder().inputType(String.class).outputType(String.class).build(graph -> {
            routes(graph, graph.start, nodes, pass, Function.identity());
            FactoryRoute.STEPS.forEach(step -> routes(graph, nodes.get(step), nodes, pass, Function.identity()));
            routes(graph, nodes.get(FactoryRoute.ROUNDS_EXHAUSTED), nodes, pass, Function.identity());
            graph.edge(askAnswers, awaitAnswers);
            graph.edge(askPerson, awaitPerson);
            routes(graph, awaitAnswers, nodes, pass, reply -> work);
            routes(graph, awaitPerson, nodes, pass, reply -> work);
            graph.edge(nodes.get(FactoryRoute.COMPLETE), graph.end);
        });
    }

    private static <F> void routes(Graph.GraphBuilder<String, String> graph, Node<?, F> from,
            Map<String, Node<String, String>> to, RunPass pass, Function<F, String> toWork) {
        boolean first = true;
        for (Map.Entry<String, Node<String, String>> target : to.entrySet()) {
            String name = target.getKey();
            Predicate<F> routed = first ? value -> pass.reroute().node().equals(name)
                    : value -> pass.route().node().equals(name);
            graph.edge(from, target.getValue(), routed, toWork);
            first = false;
        }
    }

    private static Node<String, String> node(String name, UnaryOperator<String> action) {
        return AgentNodes.builder(name).inputType(String.class).outputType(String.class)
                .action((work, context) -> action.apply(work)).build();
    }
}
