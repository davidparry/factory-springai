package com.davidparry.factory.live;

import java.util.List;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AttemptContext;
import com.davidparry.factory.domain.agent.StepAttempt;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.design.ComponentDraft;
import com.davidparry.factory.domain.memory.MemoryCodec;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.readiness.ReadinessStatus;
import com.davidparry.factory.domain.readiness.ReadinessVerdict;

/**
 * The requirements a judge must separate the way {@code readiness.feature} expects before it may
 * judge: a complete story, one missing a value, and one that contradicts itself. A judge also
 * traces a draft of the complete story, because the same model writes the traceability report.
 * Every live judge suite reviews these same texts, so their results compare.
 */
final class GoldenSet {

    /**
     * A component draft of {@link #COMPLETE_STORY} that cites AC-3 only on its second component. On
     * the board {@link #drafted} fills, the judge gets the message on which a run on the local Cloud
     * Foundry failed: asked for "requirement ids", it weighed listing REQ-1 instead, until its
     * tokens ran out.
     */
    static final ComponentDraft COMPLETE_STORY_DRAFT = new ComponentDraft(List.of(
            new ComponentDraft.Component("refund-service", "Refund Service",
                    "Refunds settled card payments in full or in part, rejects a refund larger than what is left, "
                            + "and sets the payment status.",
                    List.of("AC-1", "AC-2")),
            new ComponentDraft.Component("audit-logger", "Audit Logger",
                    "Writes the agent id, the amount and the time of every refund to the audit record.",
                    List.of("AC-3"))),
            "A service for the refunds, and a logger for the audit record each one writes.");

    static final String COMPLETE_STORY = """
            REQ-1: Refund a card payment

            As a support agent I want to refund a settled card payment, in full or in part, so that
            the customer gets their money back.

            Acceptance criteria
            AC-1: Given a settled card payment, when the agent refunds the full amount, the payment
            status becomes REFUNDED.
            AC-2: A partial refund larger than the amount still refundable is rejected with error
            REFUND_EXCEEDS_BALANCE, and nothing is refunded.
            AC-3: Every refund writes an audit record with the agent id, the amount and the time.

            Out of scope: refunds of bank transfers.

            Repository: https://github.com/davidparry/petstore-factory
            """;

    static final String UNDEFINED_RETENTION = """
            REQ-2: Remove old customer documents

            Customer documents must be kept for the retention period and then removed.

            Acceptance criteria
            AC-1: Documents older than the retention period are removed.

            Repository: https://github.com/davidparry/petstore-factory
            """;

    static final String CONTRADICTORY_SHIPPING = """
            REQ-3: Shipping fees

            Acceptance criteria
            AC-1: Orders of 50 EUR or more ship free of charge.
            AC-2: Every order pays the standard shipping fee.

            Repository: https://github.com/davidparry/petstore-factory
            """;

    private GoldenSet() {
    }

    /**
     * Fills {@code work}'s board as a run leaves it once design has drafted the components:
     * {@link #COMPLETE_STORY} as the intake posts it, a READY verdict that cites its criteria, and
     * {@link #COMPLETE_STORY_DRAFT} as a successful design step, where the checks on the task plan and
     * the traceability report read it.
     */
    /** The requirements the readiness agent judges, on the board the guard reads. */
    static void posted(MemoryStore memory, WorkId work, String requirements) {
        memory.append(work, memory.head(work), Producer.source("run-intake"),
                List.of(new NewEntry(MemoryId.REQUIREMENTS, "String", requirements)));
    }

    static void drafted(MemoryStore memory, MemoryCodec codec, WorkId work) {
        memory.append(work, memory.head(work), Producer.source("run-intake"),
                List.of(new NewEntry(MemoryId.REQUIREMENTS, "String", COMPLETE_STORY)));
        ReadinessVerdict ready = new ReadinessVerdict(ReadinessStatus.READY, 0.95, List.of(), List.of(
                "AC-1: Given a settled card payment, when the agent refunds the full amount, the payment status "
                        + "becomes REFUNDED.",
                "AC-2: A partial refund larger than the amount still refundable is rejected with error "
                        + "REFUND_EXCEEDS_BALANCE, and nothing is refunded.",
                "AC-3: Every refund writes an audit record with the agent id, the amount and the time."),
                "The requirements document contains at least one cited acceptance criterion (AC-1) and no open "
                        + "blocking questions. All criteria are specific and unambiguous.");
        memory.append(work, memory.head(work), Producer.agent(AgentId.READINESS.value()),
                List.of(codec.entry(MemoryId.DECISIONS, ready)));
        StepAttempt drafted = StepAttempt.succeeded(AttemptContext.first(StepKey.of(AgentId.DESIGN_COMPONENTS, 1)),
                AgentId.DESIGN_COMPONENTS, codec.typeOf(ComponentDraft.class), codec.encode(COMPLETE_STORY_DRAFT));
        memory.append(work, memory.head(work), Producer.agent(AgentId.DESIGN_COMPONENTS.value()),
                List.of(codec.entry(MemoryId.ATTEMPTS, drafted)));
    }
}
