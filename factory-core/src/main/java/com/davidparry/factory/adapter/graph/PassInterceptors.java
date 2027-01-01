package com.davidparry.factory.adapter.graph;

import java.util.Objects;
import java.util.Optional;

import org.springframework.ai.agent.ExecutionContext;
import org.springframework.ai.agent.graph.NodeInterceptor;
import org.springframework.ai.graph.Node;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AttemptContext;
import com.davidparry.factory.domain.agent.AttemptReport;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.assurance.Violation;
import com.davidparry.factory.domain.run.RunStatus;

/**
 * What runs around each node of a pass, from the outermost in: ownership and the kill switch, a
 * step's limits, and compaction after a step. None of them asks a person; the routes and nodes do.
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
            this.pass.checkOwner();
            if (this.pass.wiring().killSwitch().engaged()) {
                throw new RunStop(RunPass.stopped(RunStatus.TERMINATED, ReasonCode.KILL_SWITCH.code(), null));
            }
            Object output = jp.proceed(node, input, context);
            this.pass.checkOwner();
            return output;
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

    /** Compacts the board after each step that succeeds, never one that left the run waiting for a person. */
    static final class Compaction implements NodeInterceptor {

        private final RunPass pass;

        Compaction(RunPass pass) {
            this.pass = Objects.requireNonNull(pass, "pass");
        }

        @Override
        public Object aroundNode(Joinpoint jp, Node<Object, Object> node, Object input, ExecutionContext context) {
            Object output = jp.proceed(node, input, context);
            this.pass.checkOwner();
            if (FactoryRoute.STEPS.contains(node.getName()) && !this.pass.holding()) {
                this.pass.wiring().compactor().compact(this.pass.board().work());
            }
            return output;
        }
    }

    /**
     * Checks a step before and after it runs: the step it needs has succeeded, the move is one the
     * route allows, and a step that writes a checkout left the side effect it should. A failure is
     * recorded with its class and severity and the step goes on.
     */
    static final class NodeChecks implements NodeInterceptor {

        private final RunPass pass;

        NodeChecks(RunPass pass) {
            this.pass = Objects.requireNonNull(pass, "pass");
        }

        @Override
        public Object aroundNode(Joinpoint jp, Node<Object, Object> node, Object input, ExecutionContext context) {
            Optional<AgentId> step = AgentId.ids().filter(id -> id.value().equals(node.getName())).findFirst();
            StepKey key = step.map(id -> this.pass.routedStep().key()).orElse(null);
            step.ifPresent(id -> NodeCheck.before(this.pass.board(), id).forEach(violation -> record(id, violation)));
            Object output = jp.proceed(node, input, context);
            step.ifPresent(id -> NodeCheck.after(this.pass.board(), id, key, report(key), this.pass.wiring().sandbox())
                    .forEach(violation -> record(id, violation)));
            return output;
        }

        private AttemptReport report(StepKey key) {
            AttemptContext attempt = this.pass.lastAttempt();
            return attempt != null && attempt.step().equals(key) ? attempt.report() : null;
        }

        private void record(AgentId step, Violation violation) {
            this.pass.wiring().assurance().violated(this.pass.board(), step.value(), violation);
        }
    }
}
