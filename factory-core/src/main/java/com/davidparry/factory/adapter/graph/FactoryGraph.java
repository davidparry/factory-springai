package com.davidparry.factory.adapter.graph;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Predicate;

import org.springframework.ai.agent.ExecutionContext;
import org.springframework.ai.agent.graph.builtins.AgentNodes;
import org.springframework.ai.graph.Graph;
import org.springframework.ai.graph.Node;

/**
 * The graph a run's pass walks. It has a step node for each agent, from {@code architecture.survey}
 * to {@code traceability}, and nodes that wait for answers, handle readiness running out of
 * clarification rounds, escalate, and complete the run. The start and each step node have an edge to
 * every one of those nodes, and {@link FactoryRoute} picks the one the board calls for, so a pass
 * resumed after any node goes where the board says. The first edge out of a node reads the board, and
 * the others test that route. Each node's input and output is the work's id.
 */
final class FactoryGraph {

    private FactoryGraph() {
    }

    static Graph<String, String> of(RunPass pass) {
        Map<String, Node<String, String>> nodes = new LinkedHashMap<>();
        FactoryRoute.STEPS.forEach(step -> nodes.put(step, node(step, pass::step)));
        nodes.put(FactoryRoute.AWAIT_ANSWERS, node(FactoryRoute.AWAIT_ANSWERS, pass::awaitAnswers));
        nodes.put(FactoryRoute.ROUNDS_EXHAUSTED, node(FactoryRoute.ROUNDS_EXHAUSTED, pass::roundsExhausted));
        nodes.put(FactoryRoute.ESCALATE, node(FactoryRoute.ESCALATE, pass::escalate));
        nodes.put(FactoryRoute.COMPLETE, node(FactoryRoute.COMPLETE, pass::complete));
        return Graph.builder().inputType(String.class).outputType(String.class).build(graph -> {
            routes(graph, graph.start, nodes, pass);
            FactoryRoute.STEPS.forEach(step -> routes(graph, nodes.get(step), nodes, pass));
            graph.edge(nodes.get(FactoryRoute.COMPLETE), graph.end);
        });
    }

    private static void routes(Graph.GraphBuilder<String, String> graph, Node<?, String> from,
            Map<String, Node<String, String>> to, RunPass pass) {
        boolean first = true;
        for (Map.Entry<String, Node<String, String>> target : to.entrySet()) {
            String name = target.getKey();
            Predicate<String> routed = first ? work -> pass.reroute().node().equals(name)
                    : work -> pass.route().node().equals(name);
            graph.conditionalEdge(from, target.getValue(), routed);
            first = false;
        }
    }

    private static Node<String, String> node(String name, BiFunction<String, ExecutionContext, String> action) {
        return AgentNodes.builder(name).inputType(String.class).outputType(String.class).action(action).build();
    }
}
