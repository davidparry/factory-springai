package com.davidparry.factory.adapter.graph;

import java.util.Objects;
import java.util.Optional;

import org.springframework.ai.agent.ExecutionContext;
import org.springframework.ai.agent.graph.NodeInterceptor;
import org.springframework.ai.graph.Node;

import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.run.HumanGate;
import com.davidparry.factory.domain.run.RunStatus;

/**
 * What runs around each node of a pass, from the outermost in: the kill switch, the human gate, a
 * step's limits, and compaction after a step. None of them asks a person except the gate.
 */
final class PassInterceptors {

    private PassInterceptors() {
    }

    /** When the kill switch is engaged, the run is terminated before the node and no model call starts. */
    static final class KillSwitch implements NodeInterceptor {

        private final RunPass pass;

        KillSwitch(RunPass pass) {
            this.pass = Objects.requireNonNull(pass, "pass");
        }

        @Override
        public Object aroundNode(Joinpoint jp, Node<Object, Object> node, Object input, ExecutionContext context) {
            if (this.pass.wiring().killSwitch().engaged()) {
                throw new RunStop(RunPass.stopped(RunStatus.TERMINATED, ReasonCode.KILL_SWITCH.code(), null));
            }
            return jp.proceed(node, input, context);
        }
    }

    /**
     * Asks the {@link HumanGate} before every node: an open request holds the run waiting, a rejection
     * or an expiry ends it, and a success owed a review opens one.
     */
    static final class Gate implements NodeInterceptor {

        private final RunPass pass;

        Gate(RunPass pass) {
            this.pass = Objects.requireNonNull(pass, "pass");
        }

        @Override
        public Object aroundNode(Joinpoint jp, Node<Object, Object> node, Object input, ExecutionContext context) {
            Optional<HumanGate.Stop> held = this.pass.wiring().gate().check(this.pass.board());
            if (held.isPresent()) {
                throw this.pass.stop(held.get(), node.getName(), context);
            }
            return jp.proceed(node, input, context);
        }
    }

    /** Terminates the run before a step that would cross the deadline, the token budget or the step limit. */
    static final class StepLimits implements NodeInterceptor {

        private final RunPass pass;

        StepLimits(RunPass pass) {
            this.pass = Objects.requireNonNull(pass, "pass");
        }

        @Override
        public Object aroundNode(Joinpoint jp, Node<Object, Object> node, Object input, ExecutionContext context) {
            if (FactoryRoute.STEPS.contains(node.getName())) {
                Optional<String> limit = this.pass.limitReached();
                if (limit.isPresent()) {
                    throw new RunStop(RunPass.stopped(RunStatus.TERMINATED, limit.get(),
                            this.pass.routedStep().key().value()));
                }
            }
            return jp.proceed(node, input, context);
        }
    }

    /** Compacts the board after each step that succeeds. */
    static final class Compaction implements NodeInterceptor {

        private final RunPass pass;

        Compaction(RunPass pass) {
            this.pass = Objects.requireNonNull(pass, "pass");
        }

        @Override
        public Object aroundNode(Joinpoint jp, Node<Object, Object> node, Object input, ExecutionContext context) {
            Object output = jp.proceed(node, input, context);
            if (FactoryRoute.STEPS.contains(node.getName())) {
                this.pass.wiring().compactor().compact(this.pass.board().work());
            }
            return output;
        }
    }
}
