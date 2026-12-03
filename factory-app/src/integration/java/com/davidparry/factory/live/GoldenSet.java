package com.davidparry.factory.live;

import java.util.List;

import com.davidparry.factory.domain.design.ComponentDraft;

/**
 * The requirements a judge must separate the way {@code readiness.feature} expects before it may
 * judge: a complete story, one missing a value, and one that contradicts itself. A judge also
 * traces a draft of the complete story, because the same model writes the traceability report.
 * Every live judge suite reviews these same texts, so their results compare.
 */
final class GoldenSet {

    /**
     * A component draft of {@link #COMPLETE_STORY} that cites AC-3 only on its second component. Read
     * as the run's draft, it gives the judge the message on which a run on the local Cloud Foundry
     * failed: asked for "requirement ids", it weighed listing REQ-1 instead, until its tokens ran out.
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
            """;

    static final String UNDEFINED_RETENTION = """
            REQ-2: Remove old customer documents

            Customer documents must be kept for the retention period and then removed.

            Acceptance criteria
            AC-1: Documents older than the retention period are removed.
            """;

    static final String CONTRADICTORY_SHIPPING = """
            REQ-3: Shipping fees

            Acceptance criteria
            AC-1: Orders of 50 EUR or more ship free of charge.
            AC-2: Every order pays the standard shipping fee.
            """;

    private GoldenSet() {
    }
}
