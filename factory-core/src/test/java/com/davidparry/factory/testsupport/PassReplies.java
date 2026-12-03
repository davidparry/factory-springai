package com.davidparry.factory.testsupport;

import java.util.UUID;

import com.davidparry.factory.domain.memory.WorkId;

/**
 * Model replies that take a scripted run through each step of the factory pass, for tests in every
 * module: the readiness verdicts on the decision role, then the component draft, risks and task
 * plan on the design role, and the traceability report on the decision role again.
 */
public final class PassReplies {

    /** Requirements with one acceptance criterion, which every reply here cites. */
    public static final String REQUIREMENTS = "Charge the card. AC-1: the charge is in EUR.";

    public static final String READY = """
            {"status":"READY","confidence":0.9,"missing":[],"criteriaChecklist":["AC-1"],"rationale":"cited"}""";

    public static final String NEEDS = """
            {"status":"NEEDS_CLARIFICATION","confidence":0.4,"missing":["Which cards are accepted?"],\
            "criteriaChecklist":[],"rationale":"the cards are not named"}""";

    public static final String DRAFT = """
            {"components":[{"id":"billing","name":"Billing","responsibility":"charges cards",\
            "requirementIds":["AC-1"]}],"rationale":"one component"}""";

    public static final String RISKS = """
            {"risks":["a charge in the wrong currency"]}""";

    public static final String PLAN = """
            {"tasks":[{"id":"t1","requirementId":"AC-1","summary":"charge in EUR"}]}""";

    /** A plan whose task cites a criterion no component does. */
    public static final String UNTRACED = """
            {"tasks":[{"id":"t1","requirementId":"AC-9","summary":"charge"}]}""";

    public static final String REPORT = """
            {"coveredRequirementIds":["AC-1"]}""";

    private PassReplies() {
    }

    /** A work no other test's run has: runs outlive the test that started them, in a shared context. */
    public static WorkId work() {
        return new WorkId("REQ-" + UUID.randomUUID());
    }
}
